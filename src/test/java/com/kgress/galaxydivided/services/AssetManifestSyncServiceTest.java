package com.kgress.galaxydivided.services;

import com.kgress.galaxydivided.httpclient.CloudFrontAssetClient;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import com.kgress.galaxydivided.repositories.AssetManifestVersionRepository;
import com.kgress.galaxydivided.util.AssetFileUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssetManifestSyncServiceTest {

    private static final String BUCKET = "test-assets-bucket";
    private static final String CDN_BASE_URL = "https://cdn.example.com";
    private static final String MANIFEST_KEY = "manifests/v1.json";

    @TempDir
    Path tempDir;

    @Mock
    private S3Client s3Client;

    @Mock
    private AssetManifestVersionRepository manifestVersionRepository;

    @Mock
    private CloudFrontAssetClient assetClient;

    private Path localAssetsDir;
    private AssetManifestSyncService service;

    @BeforeEach
    void setUp() {
        localAssetsDir = tempDir.resolve(".local-assets");

        AssetProperties properties = new AssetProperties(
                CDN_BASE_URL,
                localAssetsDir.toString(),
                "card-data/",
                MANIFEST_KEY,
                true,
                "us-east-2",
                BUCKET
        );

        service = new AssetManifestSyncService(
                properties,
                s3Client,
                manifestVersionRepository,
                assetClient
        );
    }

    @Test
    void sync_downloadsNewAssetsCleansTempFilesAndUpsertsVersion_whenVersionIncreases() throws Exception {
        Path nestedDir = localAssetsDir.resolve("images/cards");
        Files.createDirectories(nestedDir);
        Path staleTempFile = nestedDir.resolve(
                AssetFileUtil.TEMP_PREFIX + "lothal.webp" + AssetFileUtil.TEMP_SUFFIX
        );
        Files.writeString(staleTempFile, "partial");

        String manifestJson = """
                {
                  "version": 2,
                  "assets": {
                    "cards": [
                      "images/cards/lothal.webp",
                      " ",
                      null
                    ],
                    "emptyGroup": null
                  }
                }
                """;
        stubManifestFromS3(manifestJson);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(1L);

        doAnswer(invocation -> {
            Path targetFile = invocation.getArgument(2);
            Path parent = Objects.requireNonNull(targetFile.getParent(), "targetFile parent must not be null");
            Files.createDirectories(parent);
            Files.writeString(targetFile, "webp-bytes");
            return null;
        }).when(assetClient).downloadAndWriteAtomically(
                eq(CDN_BASE_URL),
                eq("images/cards/lothal.webp"),
                eq(localAssetsDir.resolve("images/cards/lothal.webp"))
        );

        service.sync();

        assertThat(staleTempFile).doesNotExist();
        assertThat(localAssetsDir.resolve("images/cards/lothal.webp")).exists();
        verify(assetClient).downloadAndWriteAtomically(
                CDN_BASE_URL,
                "images/cards/lothal.webp",
                localAssetsDir.resolve("images/cards/lothal.webp")
        );
        verify(manifestVersionRepository).upsertVersion(MANIFEST_KEY, 2L);
    }

    @Test
    void sync_skipsUnchangedAssetAndDoesNotUpsertVersion_whenVersionIsNotIncreased() throws Exception {
        Path existingFile = localAssetsDir.resolve("images/cards/lothal.webp");
        Files.createDirectories(Objects.requireNonNull(existingFile.getParent()));
        Files.writeString(existingFile, "webp-bytes");

        stubManifestFromS3("""
                {
                  "version": 2,
                  "assets": {
                    "cards": ["images/cards/lothal.webp"]
                  }
                }
                """);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(2L);
        when(assetClient.matchesRemoteMetadata(CDN_BASE_URL, "images/cards/lothal.webp", existingFile))
                .thenReturn(true);

        service.sync();

        verify(assetClient, never()).downloadAndWriteAtomically(anyString(), anyString(), any(Path.class));
        verify(manifestVersionRepository, never()).upsertVersion(anyString(), anyLong());
    }

    @Test
    void sync_deletesEmptyLocalFileBeforeRedownloading() throws Exception {
        Path emptyFile = localAssetsDir.resolve("images/cards/x-wing.webp");
        Files.createDirectories(Objects.requireNonNull(emptyFile.getParent()));
        Files.createFile(emptyFile);

        stubManifestFromS3("""
                {
                  "version": 1,
                  "assets": {
                    "cards": ["images/cards/x-wing.webp"]
                  }
                }
                """);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(1L);

        service.sync();

        verify(assetClient, never()).matchesRemoteMetadata(anyString(), anyString(), any(Path.class));
        verify(assetClient).downloadAndWriteAtomically(CDN_BASE_URL, "images/cards/x-wing.webp", emptyFile);
        verify(manifestVersionRepository, never()).upsertVersion(anyString(), anyLong());
    }

    @Test
    void sync_skipsVersionUpdate_whenAnyAssetDownloadFailsWithIOException() throws Exception {
        stubManifestFromS3("""
                {
                  "version": 3,
                  "assets": {
                    "cards": ["images/cards/boba-fett.webp"]
                  }
                }
                """);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(2L);
        doThrow(new IOException("CDN timeout"))
                .when(assetClient)
                .downloadAndWriteAtomically(anyString(), anyString(), any(Path.class));

        service.sync();

        verify(manifestVersionRepository, never()).upsertVersion(anyString(), anyLong());
    }

    @Test
    void sync_recordsFailureAndSkipsVersionUpdate_whenPathTraversalIsAttempted() throws IOException, InterruptedException {
        stubManifestFromS3("""
                {
                  "version": 3,
                  "assets": {
                    "cards": ["../../etc/passwd"]
                  }
                }
                """);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(2L);

        service.sync();

        verify(assetClient, never()).downloadAndWriteAtomically(anyString(), anyString(), any(Path.class));
        verify(manifestVersionRepository, never()).upsertVersion(anyString(), anyLong());
    }

    @Test
    void sync_handlesEmptyManifestAssetsWithoutUpsertingVersion() {
        stubManifestFromS3("""
                {
                  "version": 5,
                  "assets": {}
                }
                """);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(5L);

        service.sync();

        verifyNoInteractions(assetClient);
        verify(manifestVersionRepository, never()).upsertVersion(anyString(), anyLong());
    }

    @Test
    void sync_wrapsS3Exception_whenManifestFetchFails() {
        S3Exception s3Exception = (S3Exception) S3Exception.builder()
                .message("Access Denied")
                .statusCode(403)
                .build();
        when(s3Client.getObject(any(GetObjectRequest.class), any(ResponseTransformer.class)))
                .thenThrow(s3Exception);

        assertThatThrownBy(() -> service.sync())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to sync asset manifest '" + MANIFEST_KEY + "'")
                .hasMessageContaining("from S3 bucket '" + BUCKET + "'")
                .hasCause(s3Exception);

        verifyNoInteractions(manifestVersionRepository, assetClient);
    }

    @Test
    void sync_wrapsIOException_whenManifestJsonIsMalformed() {
        stubManifestFromS3("{ not-valid-json");

        assertThatThrownBy(() -> service.sync())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to sync asset manifest '" + MANIFEST_KEY + "'");

        verifyNoInteractions(manifestVersionRepository, assetClient);
    }

    @Test
    void sync_cleansTempFilesMatchingCustomStaticPredicate() throws Exception {
        Path staleTempFile = localAssetsDir.resolve("custom.stale");
        Files.createDirectories(localAssetsDir);
        Files.writeString(staleTempFile, "partial");

        stubManifestFromS3("""
                {
                  "version": 1,
                  "assets": {}
                }
                """);
        when(manifestVersionRepository.findVersion(MANIFEST_KEY)).thenReturn(1L);

        try (MockedStatic<AssetFileUtil> mockedUtil = mockStatic(AssetFileUtil.class)) {
            mockedUtil.when(() -> AssetFileUtil.isTempFile(any(Path.class)))
                    .thenAnswer(invocation -> {
                        Path path = invocation.getArgument(0);
                        return path.getFileName().toString().endsWith(".stale");
                    });

            service.sync();
        }

        assertThat(staleTempFile).doesNotExist();
    }

    private void stubManifestFromS3(String json) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ResponseInputStream<GetObjectResponse> stream = new ResponseInputStream<>(
                GetObjectResponse.builder().build(),
                AbortableInputStream.create(new ByteArrayInputStream(bytes))
        );
        when(s3Client.getObject(any(GetObjectRequest.class), any(ResponseTransformer.class)))
                .thenReturn(stream);
    }
}

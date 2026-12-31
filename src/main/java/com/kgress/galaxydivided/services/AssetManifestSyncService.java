package com.kgress.galaxydivided.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kgress.galaxydivided.httpclient.CloudFrontAssetClient;
import com.kgress.galaxydivided.models.annotations.ConditionalOnLocalAssetSync;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import com.kgress.galaxydivided.repositories.AssetManifestVersionRepository;
import com.kgress.galaxydivided.util.AssetFileUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

/**
 * Downloads the asset manifest from S3 and syncs assets into a local git-ignored directory
 * when {@code sync-enabled=true} to cut down CDN requests during local development.
 */
@Slf4j
@Service
@ConditionalOnLocalAssetSync
public class AssetManifestSyncService {

    private static final int MAX_CONCURRENT_DOWNLOADS = 12;

    private final AssetProperties properties;
    private final S3Client s3Client;
    private final AssetManifestVersionRepository manifestVersionRepository;
    private final CloudFrontAssetClient assetClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AssetManifestSyncService(
            AssetProperties properties,
            S3Client s3Client,
            AssetManifestVersionRepository manifestVersionRepository,
            CloudFrontAssetClient assetClient
    ) {
        this.properties = properties;
        this.s3Client = s3Client;
        this.manifestVersionRepository = manifestVersionRepository;
        this.assetClient = assetClient;
    }

    public void sync() {
        final var cdnBaseUrl = properties.imageRemoteBaseUrl();
        final var localRoot = Path.of(properties.localDir());

        try {
            Files.createDirectories(localRoot);
            cleanupStaleTempFiles(localRoot);

            final var remoteManifest = fetchManifestFromS3(properties.manifestKey());
            final var remoteAssetPaths = remoteManifest.allAssetPaths();
            final var previousVersion = manifestVersionRepository.findVersion(properties.manifestKey());
            final var manifestVersionIncreased = remoteManifest.version() > previousVersion;

            final var concurrencyLimit = new Semaphore(MAX_CONCURRENT_DOWNLOADS);
            final List<Future<AssetOutcome>> futures;

            try (final var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                futures = remoteAssetPaths.stream()
                        .map(assetPath -> executor.submit(() -> syncAssetWithLimit(
                                concurrencyLimit,
                                cdnBaseUrl,
                                localRoot,
                                assetPath,
                                previousVersion,
                                remoteManifest.version()
                        )))
                        .toList();
            }

            int downloaded = 0;
            int skipped = 0;
            final List<String> failedAssets = new ArrayList<>();

            for (int i = 0; i < futures.size(); i++) {
                final var assetPath = remoteAssetPaths.get(i);
                final var future = futures.get(i);
                try {
                    final var outcome = future.resultNow();
                    switch (outcome.status()) {
                        case DOWNLOADED -> downloaded++;
                        case SKIPPED -> skipped++;
                        case FAILED -> failedAssets.add(outcome.assetPath());
                    }
                } catch (IllegalStateException e) {
                    failedAssets.add(assetPath);
                    log.error("Unexpected failure syncing asset '{}'", assetPath, future.exceptionNow());
                }
            }

            if (failedAssets.isEmpty() && manifestVersionIncreased) {
                manifestVersionRepository.upsertVersion(properties.manifestKey(), remoteManifest.version());
            } else if (!failedAssets.isEmpty()) {
                log.warn(
                        "Skipping manifest version update due to {} failed asset download(s); will retry on next sync.",
                        failedAssets.size()
                );
            }

            log.info(
                    "Completed syncing assets from CloudFront: {} downloaded, {} skipped, {} failed (manifest DB v{} -> S3 v{})",
                    downloaded,
                    skipped,
                    failedAssets.size(),
                    previousVersion,
                    remoteManifest.version()
            );
        } catch (IOException | S3Exception e) {
            throw new IllegalStateException(
                    "Failed to sync asset manifest '" + properties.manifestKey()
                            + "' from S3 bucket '" + properties.s3Bucket() + "'",
                    e
            );
        }
    }

    private AssetOutcome syncAssetWithLimit(
            Semaphore concurrencyLimit,
            String cdnBaseUrl,
            Path localRoot,
            String assetPath,
            long previousVersion,
            long remoteVersion
    ) {
        try {
            concurrencyLimit.acquire();
            try {
                final var downloaded = syncSingleAsset(
                        cdnBaseUrl,
                        localRoot,
                        assetPath,
                        previousVersion,
                        remoteVersion
                );
                return new AssetOutcome(
                        assetPath,
                        downloaded ? OutcomeStatus.DOWNLOADED : OutcomeStatus.SKIPPED
                );
            } finally {
                concurrencyLimit.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while syncing asset '{}'", assetPath, e);
            return new AssetOutcome(assetPath, OutcomeStatus.FAILED);
        } catch (IOException e) {
            log.error("Failed to sync asset '{}' from CloudFront", assetPath, e);
            return new AssetOutcome(assetPath, OutcomeStatus.FAILED);
        }
    }

    private boolean syncSingleAsset(
            String cdnBaseUrl,
            Path localRoot,
            String assetPath,
            long previousVersion,
            long remoteVersion
    ) throws IOException, InterruptedException {
        final var targetFile = resolveSafePath(localRoot, assetPath);

        if (hasValidLocalFile(targetFile) && assetClient.matchesRemoteMetadata(cdnBaseUrl, assetPath, targetFile)) {
            log.debug(
                    "Skipping unchanged asset (manifest DB v{} -> S3 v{}): {}",
                    previousVersion,
                    remoteVersion,
                    assetPath
            );
            return false;
        }

        assetClient.downloadAndWriteAtomically(cdnBaseUrl, assetPath, targetFile);
        log.info("Synced asset from CloudFront (manifest v{}): {}", remoteVersion, assetPath);
        return true;
    }

    private AssetManifest fetchManifestFromS3(String manifestKey) throws IOException {
        final var request = GetObjectRequest.builder()
                .bucket(properties.s3Bucket())
                .key(manifestKey)
                .build();
        try (var inputStream = s3Client.getObject(request, ResponseTransformer.toInputStream())) {
            return objectMapper.readValue(inputStream, AssetManifest.class);
        }
    }

    private boolean hasValidLocalFile(Path targetFile) throws IOException {
        if (!Files.exists(targetFile)) {
            return false;
        }
        if (Files.size(targetFile) > 0) {
            return true;
        }
        log.warn("Removing empty local asset before re-downloading: {}", targetFile);
        Files.deleteIfExists(targetFile);
        return false;
    }

    private Path resolveSafePath(Path localRoot, String key) {
        final var resolved = localRoot.resolve(key).normalize();
        if (!resolved.startsWith(localRoot)) {
            throw new IllegalArgumentException("Manifest key escapes local asset directory: " + key);
        }
        return resolved;
    }

    private void cleanupStaleTempFiles(Path localRoot) throws IOException {
        int deletedCount = 0;
        try (final var walk = Files.walk(localRoot)) {
            final var staleFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(AssetFileUtil::isTempFile)
                    .toList();

            for (Path staleFile : staleFiles) {
                if (Files.deleteIfExists(staleFile)) {
                    deletedCount++;
                }
            }
        }
        if (deletedCount > 0) {
            log.info("Cleaned up {} stale temporary asset file(s) from {}", deletedCount, localRoot);
        }
    }

    private enum OutcomeStatus {
        DOWNLOADED,
        SKIPPED,
        FAILED
    }

    private record AssetOutcome(String assetPath, OutcomeStatus status) {
    }

    private record AssetManifest(
            long version,
            Map<String, List<String>> assets
    ) {
        List<String> allAssetPaths() {
            if (assets == null || assets.isEmpty()) {
                return List.of();
            }
            return assets.values().stream()
                    .filter(Objects::nonNull)
                    .flatMap(List::stream)
                    .filter(path -> path != null && !path.isBlank())
                    .toList();
        }
    }
}

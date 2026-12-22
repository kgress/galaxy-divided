package com.kgress.galaxydivided.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import com.kgress.galaxydivided.models.data.CardData;
import com.kgress.galaxydivided.repositories.CardRepository;
import com.kgress.galaxydivided.resolvers.CardImagePathResolver;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.paginators.ListObjectsV2Iterable;

@ExtendWith(MockitoExtension.class)
class S3CardDataSyncServiceTest {

    private static final String BUCKET = "test-assets-bucket";
    private static final String CARD_DATA_DIR = "card-data/";

    @Mock
    private S3Client s3Client;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private CardImagePathResolver cardImagePathResolver;

    @Mock
    private PlatformTransactionManager transactionManager;

    private S3CardDataSyncService service;

    @BeforeEach
    void setUp() {
        AssetProperties properties = new AssetProperties(
                "https://cdn.example.com",
                ".local-assets",
                CARD_DATA_DIR,
                "manifests/v1.json",
                false,
                "us-east-2",
                BUCKET
        );

        service = new S3CardDataSyncService(
                properties,
                s3Client,
                cardRepository,
                cardImagePathResolver,
                transactionManager
        );
    }

    private void stubTransactionManager() {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    }

    @Test
    void sync_upsertsCardsAndVersion_whenRemoteVersionIsHigher() {
        stubTransactionManager();
        stubListedKeys("card-data/", "card-data/notes.txt", "card-data/core-set.json");
        stubGetObjectJson("card-data/core-set.json", validCardSetJson(2));
        when(cardRepository.findSetDataVersion("CORE_SET")).thenReturn(1);

        service.sync();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CardData>> cardsCaptor = ArgumentCaptor.forClass(List.class);
        verify(cardRepository).findSetDataVersion("CORE_SET");
        verify(cardRepository).upsertCards(cardsCaptor.capture(), any());
        verify(cardRepository).upsertSetDataVersion("CORE_SET", 2);
        verify(transactionManager).commit(any());
    }

    @Test
    void sync_skipsUpsert_whenRemoteVersionEqualsCurrentVersion() {
        stubTransactionManager();
        stubListedKeys("card-data/core-set.json");
        stubGetObjectJson("card-data/core-set.json", validCardSetJson(2));
        when(cardRepository.findSetDataVersion("CORE_SET")).thenReturn(2);

        service.sync();

        verify(cardRepository).findSetDataVersion("CORE_SET");
        verify(cardRepository, never()).upsertCards(any(), any());
        verify(cardRepository, never()).upsertSetDataVersion(any(), eq(2));
    }

    @Test
    void sync_skipsUpsert_whenRemoteVersionIsLowerThanCurrentVersion() {
        stubTransactionManager();
        stubListedKeys("card-data/core-set.json");
        stubGetObjectJson("card-data/core-set.json", validCardSetJson(1));
        when(cardRepository.findSetDataVersion("CORE_SET")).thenReturn(3);

        service.sync();

        verify(cardRepository).findSetDataVersion("CORE_SET");
        verify(cardRepository, never()).upsertCards(any(), any());
        verify(cardRepository, never()).upsertSetDataVersion(any(), eq(1));
    }

    @Test
    void sync_throwsIllegalStateException_whenCardDataFileIsEmpty() {
        stubListedKeys("card-data/empty.json");
        stubGetObjectJson("card-data/empty.json", """
                {
                  "version": 1,
                  "cardData": []
                }
                """);

        assertThatThrownBy(() -> service.sync())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Card data file is empty at S3 key 'card-data/empty.json'");

        verifyNoInteractions(cardRepository);
    }

    @Test
    void sync_wrapsS3Exception_whenListingObjectsFails() {
        S3Exception s3Exception = (S3Exception) S3Exception.builder()
                .message("Access Denied")
                .statusCode(403)
                .build();
        when(s3Client.listObjectsV2Paginator(any(ListObjectsV2Request.class)))
                .thenThrow(s3Exception);

        assertThatThrownBy(() -> service.sync())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to sync card sets from S3 bucket '" + BUCKET + "'")
                .hasMessageContaining("under prefix '" + CARD_DATA_DIR + "'")
                .hasCause(s3Exception);

        verifyNoInteractions(cardRepository);
    }

    @Test
    void sync_wrapsS3Exception_whenGettingObjectFails() {
        stubListedKeys("card-data/core-set.json");
        S3Exception s3Exception = (S3Exception) S3Exception.builder()
                .message("NoSuchKey")
                .statusCode(404)
                .build();
        when(s3Client.getObject(any(GetObjectRequest.class), any(ResponseTransformer.class)))
                .thenThrow(s3Exception);

        assertThatThrownBy(() -> service.sync())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to sync card data from S3 key 'card-data/core-set.json'")
                .hasCause(s3Exception);

        verifyNoInteractions(cardRepository);
    }

    @Test
    void sync_wrapsIOException_whenJsonIsMalformed() {
        stubListedKeys("card-data/corrupt.json");
        stubGetObjectJson("card-data/corrupt.json", "{ not-valid-json");

        assertThatThrownBy(() -> service.sync())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to sync card data from S3 key 'card-data/corrupt.json'");

        verifyNoInteractions(cardRepository);
    }

    private void stubListedKeys(String... keys) {
        List<S3Object> s3Objects = Arrays.stream(keys)
                .map(key -> S3Object.builder().key(key).build())
                .toList();

        SdkIterable<S3Object> contentsIterable = s3Objects::iterator;

        ListObjectsV2Iterable iterable = mock(ListObjectsV2Iterable.class);
        when(iterable.contents()).thenReturn(contentsIterable);
        when(s3Client.listObjectsV2Paginator(any(ListObjectsV2Request.class))).thenReturn(iterable);
    }

    private void stubGetObjectJson(String expectedKey, String json) {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ResponseInputStream<GetObjectResponse> stream = new ResponseInputStream<>(
                GetObjectResponse.builder().build(),
                AbortableInputStream.create(new ByteArrayInputStream(bytes))
        );

        when(s3Client.getObject(
                org.mockito.ArgumentMatchers.argThat((GetObjectRequest req) ->
                        req != null && BUCKET.equals(req.bucket()) && expectedKey.equals(req.key())),
                any(ResponseTransformer.class)
        )).thenReturn(stream);
    }

    private static String validCardSetJson(int version) {
        return """
                {
                  "version": %d,
                  "cardData": [
                    {
                      "cardName": "Lothal",
                      "factionType": "REBEL",
                      "cardType": "BASE",
                      "cardSet": "CORE_SET",
                      "starterCard": false,
                      "uniqueCard": false,
                      "hitPoints": 10,
                      "cost": null,
                      "attack": null,
                      "resources": null,
                      "force": null,
                      "traits": [],
                      "abilityTitle": null,
                      "ability": null,
                      "flavorText": null,
                      "targetValue": null,
                      "reward": null,
                      "imageSource": null
                    }
                  ]
                }
                """.formatted(version);
    }
}

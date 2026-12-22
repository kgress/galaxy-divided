package com.kgress.galaxydivided.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import com.kgress.galaxydivided.models.data.CardData;
import com.kgress.galaxydivided.models.data.CardSetSyncResult;
import com.kgress.galaxydivided.repositories.CardRepository;
import com.kgress.galaxydivided.resolvers.CardImagePathResolver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * This service is responsible for syncing the card data JSON files from s3 into the DB
 */
@Slf4j
@Service
public class S3CardDataSyncService {

    private final AssetProperties properties;
    private final S3Client s3Client;
    private final CardRepository cardRepository;
    private final CardImagePathResolver cardImagePathResolver;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public S3CardDataSyncService(
            AssetProperties properties,
            S3Client s3Client,
            CardRepository cardRepository,
            CardImagePathResolver cardImagePathResolver,
            PlatformTransactionManager transactionManager
    ) {
        this.properties = properties;
        this.s3Client = s3Client;
        this.cardRepository = cardRepository;
        this.cardImagePathResolver = cardImagePathResolver;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public void sync() {
        final var cardDataDir = properties.cardDataDir();

        try {
            final var keys = listJsonKeys(cardDataDir);
            final var results = keys.stream()
                    .flatMap(key -> syncCardSetFile(key).stream())
                    .toList();

            final long updatedSets = results.stream()
                    .filter(CardSetSyncResult::updated)
                    .count();
            final int totalUpserted = results.stream()
                    .mapToInt(CardSetSyncResult::upsertedCount)
                    .sum();

            log.info(
                    "Card data sync summary: setsEvaluated={}, setsUpdated={}, cardsUpserted={}",
                    results.size(),
                    updatedSets,
                    totalUpserted
            );
        } catch (S3Exception e) {
            throw new IllegalStateException(
                    "Failed to sync card sets from S3 bucket '"
                            + properties.s3Bucket()
                            + "' under prefix '"
                            + cardDataDir
                            + "'",
                    e
            );
        }
    }

    private List<CardSetSyncResult> syncCardSetFile(String s3Key) {
        try {
            final var cardDataFile = readCardDataFile(s3Key);
            final var cards = cardDataFile.cardData();

            if (cards.isEmpty()) {
                throw new IllegalStateException("Card data file is empty at S3 key '" + s3Key + "'");
            }

            final Map<String, List<CardData>> cardsBySet = cards.stream()
                    .collect(Collectors.groupingBy(card -> card.cardSet().name()));

            return cardsBySet.entrySet().stream()
                    .map(entry -> upsertData(s3Key, cardDataFile.version(), entry.getKey(), entry.getValue()))
                    .toList();
        } catch (IOException | S3Exception e) {
            throw new IllegalStateException(
                    "Failed to sync card data from S3 key '%s'".formatted(s3Key),
                    e
            );
        }
    }

    private CardSetSyncResult upsertData(
            String s3Key,
            int remoteVersion,
            String cardSetName,
            List<CardData> setCards
    ) {
        return transactionTemplate.execute(status -> {
            final var currentVersion = cardRepository.findSetDataVersion(cardSetName);
            final boolean isVersionIncreased = remoteVersion > currentVersion;

            if (!isVersionIncreased) {
                log.info(
                        "Skipping card data sync for {} from {} (S3 v{} <= DB v{})",
                        cardSetName,
                        s3Key,
                        remoteVersion,
                        currentVersion
                );
                return new CardSetSyncResult(cardSetName, false, currentVersion, remoteVersion, 0);
            }

            cardRepository.upsertCards(setCards, cardImagePathResolver::resolveImageSource);
            cardRepository.upsertSetDataVersion(cardSetName, remoteVersion);

            log.info(
                    "Upserted {} cards for {} from {} (DB v{} -> v{})",
                    setCards.size(),
                    cardSetName,
                    s3Key,
                    currentVersion,
                    remoteVersion
            );
            return new CardSetSyncResult(cardSetName, true, currentVersion, remoteVersion, setCards.size());
        });
    }

    private List<String> listJsonKeys(String prefix) {
        final var request = ListObjectsV2Request.builder()
                .bucket(properties.s3Bucket())
                .prefix(prefix)
                .build();

        return s3Client.listObjectsV2Paginator(request).contents().stream()
                .map(S3Object::key)
                .filter(key -> key != null && !key.endsWith("/") && key.endsWith(".json"))
                .sorted()
                .toList();
    }

    private CardSetDataFile readCardDataFile(String key) throws IOException {
        final var request = GetObjectRequest.builder()
                .bucket(properties.s3Bucket())
                .key(key)
                .build();
        try (var inputStream = s3Client.getObject(request, ResponseTransformer.toInputStream())) {
            return objectMapper.readValue(inputStream, CardSetDataFile.class);
        }
    }

    private record CardSetDataFile(
            int version,
            List<CardData> cardData
    ) {
        public CardSetDataFile {
            cardData = cardData == null ? List.of() : List.copyOf(cardData);
        }
    }
}

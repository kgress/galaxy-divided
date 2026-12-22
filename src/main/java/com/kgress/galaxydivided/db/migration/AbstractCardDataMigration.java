package com.kgress.galaxydivided.db.migration;

import com.kgress.galaxydivided.models.data.AssetManifest;
import com.kgress.galaxydivided.models.data.CardData;
import java.io.InputStream;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import com.kgress.galaxydivided.models.migration.CardInsert;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import tools.jackson.databind.ObjectMapper;

public abstract class AbstractCardDataMigration extends BaseJavaMigration {

    private static final String VARCHAR_SQL_TYPE = "varchar";
    private static final String DEFAULT_MANIFEST_PATH = "asset-manifest.txt";
    private static final ObjectMapper DEFAULT_OBJECT_MAPPER = new ObjectMapper();

    private static final String INSERT_SQL_STATEMENT = """
            INSERT INTO card (
                card_set, card_type, starter_card, cost, attack, resources, force,
                faction_type, unique_card, card_name, traits, ability_title, ability,
                flavor_text, target_value, reward, hit_points, image_source
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final ClassPathResource jsonCardDataLocation;
    private final ClassPathResource assetManifestLocation;
    private final ObjectMapper objectMapper;

    protected AbstractCardDataMigration(ClassPathResource jsonCardDataLocation) {
        this(
                jsonCardDataLocation,
                new ClassPathResource(DEFAULT_MANIFEST_PATH),
                DEFAULT_OBJECT_MAPPER
        );
    }

    AbstractCardDataMigration(
            ClassPathResource jsonCardDataLocation,
            ClassPathResource assetManifestLocation,
            ObjectMapper objectMapper
    ) {
        this.jsonCardDataLocation = jsonCardDataLocation;
        this.assetManifestLocation = assetManifestLocation;
        this.objectMapper = objectMapper;
    }

    @Override
    public void migrate(Context context) throws Exception {
        final var connection = context.getConnection();
        final var jdbcOperations = createJdbcOperations(connection);
        final var assetManifest = loadManifest(assetManifestLocation);
        final var cards = readCards(jsonCardDataLocation);

        migrateCards(connection, jdbcOperations, assetManifest, cards);
    }

    JdbcOperations createJdbcOperations(Connection connection) {
        return new JdbcTemplate(new SingleConnectionDataSource(connection, true));
    }

    AssetManifest loadManifest(ClassPathResource manifestResource) throws Exception {
        return AssetManifest.fromResource(manifestResource);
    }

    CardData[] readCards(ClassPathResource jsonResource) throws Exception {
        try (InputStream inputStream = jsonResource.getInputStream()) {
            return objectMapper.readValue(inputStream, CardData[].class);
        }
    }

    void migrateCards(
            Connection connection,
            JdbcOperations jdbcOperations,
            AssetManifest manifest,
            CardData[] cards
    ) throws Exception {
        if (cards.length == 0) {
            return;
        }

        if (jdbcOperations instanceof JdbcTemplate jdbcTemplate) {
            final CardInsert[] rows = new CardInsert[cards.length];
            for (int i = 0; i < cards.length; i++) {
                rows[i] = toCardInsert(connection, manifest, cards[i]);
            }
            jdbcTemplate.batchUpdate(INSERT_SQL_STATEMENT, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    rows[i].bindTo(ps);
                }

                @Override
                public int getBatchSize() {
                    return rows.length;
                }
            });
            return;
        }

        for (CardData card : cards) {
            jdbcOperations.update(INSERT_SQL_STATEMENT, toInsertArgs(connection, manifest, card));
        }
    }

    CardInsert toCardInsert(Connection connection, AssetManifest manifest, CardData card) throws Exception {
        return new CardInsert(
                card.cardSet().name(),
                card.cardType().name(),
                card.starterCard(),
                card.cost(),
                card.attack(),
                card.resources(),
                card.force(),
                card.factionType().name(),
                card.uniqueCard(),
                card.cardName(),
                convertTraitsToSQLArray(connection, card.traits()),
                card.abilityTitle(),
                card.ability(),
                card.flavorText(),
                card.targetValue(),
                card.reward(),
                card.hitPoints(),
                manifest.resolveImageSource(card)
        );
    }

    Object[] toInsertArgs(Connection connection, AssetManifest manifest, CardData card) throws Exception {
        return toCardInsert(connection, manifest, card).toArgs();
    }

    Array convertTraitsToSQLArray(Connection connection, List<String> traits) throws Exception {
        if (traits == null || traits.isEmpty()) {
            return null;
        }
        return connection.createArrayOf(VARCHAR_SQL_TYPE, traits.toArray(String[]::new));
    }
}

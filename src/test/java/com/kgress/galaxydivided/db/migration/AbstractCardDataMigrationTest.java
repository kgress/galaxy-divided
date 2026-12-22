package com.kgress.galaxydivided.db.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kgress.galaxydivided.models.data.AssetManifest;
import com.kgress.galaxydivided.models.data.CardData;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.sql.Connection;
import java.util.List;

import com.kgress.galaxydivided.models.migration.CardInsert;
import org.flywaydb.core.api.migration.Context;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcOperations;
import tools.jackson.databind.ObjectMapper;

class AbstractCardDataMigrationTest {

    private static final ObjectMapper FIXTURE_MAPPER = new ObjectMapper();

    private static final String SAMPLE_CARDS_JSON = """
            [
              {
                "cardSet": "CORE_SET",
                "factionType": "REBEL",
                "cardType": "UNIT",
                "starterCard": false,
                "cost": 8,
                "attack": 6,
                "resources": null,
                "force": 2,
                "uniqueCard": true,
                "cardName": "Luke Skywalker",
                "traits": ["Jedi"],
                "abilityTitle": null,
                "ability": "If the Force is with you, destroy a capital ship your opponent has in play.",
                "flavorText": "\\"I am a Jedi, like my father before me.\\"",
                "targetValue": 8,
                "reward": "Reward: Gain 4 resources and 4 force.",
                "hitPoints": null
              }
            ]
            """;

    private static final CardData[] SAMPLE_CARDS = parseSampleCards();

    @Test
    void readCards_deserializesCardArrayUsingInjectedObjectMapper() throws Exception {
        final ObjectMapper objectMapper = mock(ObjectMapper.class);
        final CardData[] expected = new CardData[] {mock(CardData.class)};
        final ClassPathResource jsonResource = stubbedResource(SAMPLE_CARDS_JSON);

        when(objectMapper.readValue(any(InputStream.class), eq(CardData[].class)))
                .thenReturn(expected);

        final var migration = migration(jsonResource, objectMapper, null, null);

        assertThat(migration.readCards(jsonResource)).isSameAs(expected);
        verify(objectMapper).readValue(any(InputStream.class), eq(CardData[].class));
    }

    @Test
    void readCards_propagatesIoExceptionWhenResourceFails() throws Exception {
        final ClassPathResource jsonResource = mock(ClassPathResource.class);
        when(jsonResource.getInputStream()).thenThrow(new IOException("missing json"));

        final var migration = migration(jsonResource, FIXTURE_MAPPER, null, null);

        assertThatThrownBy(() -> migration.readCards(jsonResource))
                .isInstanceOf(IOException.class)
                .hasMessage("missing json");
    }

    @Test
    void convertTraitsToSQLArray_returnsNullForNullOrEmptyTraits() throws Exception {
        final var migration = defaultMigration();
        final Connection connection = mock(Connection.class);

        assertThat(migration.convertTraitsToSQLArray(connection, null)).isNull();
        assertThat(migration.convertTraitsToSQLArray(connection, List.of())).isNull();
        verify(connection, never()).createArrayOf(anyString(), any());
    }

    @Test
    void convertTraitsToSQLArray_createsVarcharArrayForNonEmptyTraits() throws Exception {
        final var migration = defaultMigration();
        final Connection connection = mock(Connection.class);
        final Array expectedArray = mock(Array.class);

        when(connection.createArrayOf(eq("varchar"), aryEq(new String[] {"Jedi"})))
                .thenReturn(expectedArray);

        final Array actual = migration.convertTraitsToSQLArray(connection, List.of("Jedi"));

        assertThat(actual).isSameAs(expectedArray);
    }

    @Test
    void toCardInsert_mapsEnumsTraitsAndResolvedImageSourceInColumnOrder() throws Exception {
        final var migration = defaultMigration();
        final CardData card = SAMPLE_CARDS[0];
        final AssetManifest manifest = mock(AssetManifest.class);
        final Connection connection = mock(Connection.class);
        final Array traitsArray = mock(Array.class);

        when(manifest.resolveImageSource(card)).thenReturn("images/cards/core-set/luke-skywalker.webp");
        when(connection.createArrayOf(eq("varchar"), aryEq(new String[] {"Jedi"})))
                .thenReturn(traitsArray);

        final CardInsert row = migration.toCardInsert(connection, manifest, card);

        assertThat(row).isEqualTo(new CardInsert(
                "CORE_SET",
                "UNIT",
                false,
                8,
                6,
                null,
                2,
                "REBEL",
                true,
                "Luke Skywalker",
                traitsArray,
                null,
                "If the Force is with you, destroy a capital ship your opponent has in play.",
                "\"I am a Jedi, like my father before me.\"",
                8,
                "Reward: Gain 4 resources and 4 force.",
                null,
                "images/cards/core-set/luke-skywalker.webp"
        ));
        assertThat(row.toArgs()).containsExactly(
                "CORE_SET",
                "UNIT",
                false,
                8,
                6,
                null,
                2,
                "REBEL",
                true,
                "Luke Skywalker",
                traitsArray,
                null,
                "If the Force is with you, destroy a capital ship your opponent has in play.",
                "\"I am a Jedi, like my father before me.\"",
                8,
                "Reward: Gain 4 resources and 4 force.",
                null,
                "images/cards/core-set/luke-skywalker.webp"
        );
    }

    @Test
    void toCardInsert_leavesTraitsNullWhenCardHasNoTraits() throws Exception {
        final var migration = defaultMigration();
        final String emptyTraitsJson = """
                {
                  "cardSet": "CORE_SET",
                  "factionType": "REBEL",
                  "cardType": "UNIT",
                  "starterCard": false,
                  "cost": 1,
                  "attack": 1,
                  "resources": null,
                  "force": null,
                  "uniqueCard": false,
                  "cardName": "Empty Traits Card",
                  "traits": [],
                  "abilityTitle": null,
                  "ability": null,
                  "flavorText": null,
                  "targetValue": null,
                  "reward": null,
                  "hitPoints": null
                }
                """;
        final CardData cardWithoutTraits = FIXTURE_MAPPER.readValue(emptyTraitsJson, CardData.class);
        final AssetManifest manifest = mock(AssetManifest.class);
        final Connection connection = mock(Connection.class);

        when(manifest.resolveImageSource(cardWithoutTraits))
                .thenReturn("images/cards/core-set/empty.webp");

        final CardInsert row = migration.toCardInsert(connection, manifest, cardWithoutTraits);

        assertThat(row.traits()).isNull();
        verify(connection, never()).createArrayOf(anyString(), any());
    }

    @Test
    void migrateCards_updatesJdbcOperationsOncePerCard() throws Exception {
        final var migration = defaultMigration();
        final JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        final AssetManifest manifest = mock(AssetManifest.class);
        final Connection connection = mock(Connection.class);
        final Array traitsArray = mock(Array.class);

        when(manifest.resolveImageSource(SAMPLE_CARDS[0]))
                .thenReturn("images/cards/core-set/luke-skywalker.webp");
        when(connection.createArrayOf(eq("varchar"), aryEq(new String[] {"Jedi"})))
                .thenReturn(traitsArray);

        migration.migrateCards(connection, jdbcOperations, manifest, SAMPLE_CARDS);

        verify(jdbcOperations, times(1)).update(anyString(), any(Object[].class));
    }

    @Test
    void migrateCards_skipsUpdatesForEmptyArray() throws Exception {
        final var migration = defaultMigration();
        final JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        final AssetManifest manifest = mock(AssetManifest.class);
        final Connection connection = mock(Connection.class);

        migration.migrateCards(connection, jdbcOperations, manifest, new CardData[0]);

        verify(jdbcOperations, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void migrate_usesOverrideableManifestLoaderAndWritesRows() throws Exception {
        final ClassPathResource jsonResource = stubbedResource(SAMPLE_CARDS_JSON);
        final AssetManifest manifest = mock(AssetManifest.class);
        final JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        final Connection connection = mock(Connection.class);
        final Array traitsArray = mock(Array.class);
        final Context context = mock(Context.class);

        final var migration = migration(jsonResource, FIXTURE_MAPPER, manifest, jdbcOperations);

        when(context.getConnection()).thenReturn(connection);
        when(connection.createArrayOf(eq("varchar"), aryEq(new String[] {"Jedi"})))
                .thenReturn(traitsArray);
        when(manifest.resolveImageSource(any(CardData.class)))
                .thenReturn("images/cards/core-set/luke-skywalker.webp");

        migration.migrate(context);

        verify(connection).createArrayOf(eq("varchar"), aryEq(new String[] {"Jedi"}));
        verify(jdbcOperations, times(1)).update(anyString(), any(Object[].class));
    }

    private static V999__TestCardDataMigration defaultMigration() {
        return migration(mock(ClassPathResource.class), FIXTURE_MAPPER, null, null);
    }

    private static V999__TestCardDataMigration migration(
            ClassPathResource jsonResource,
            ObjectMapper objectMapper,
            AssetManifest manifestOverride,
            JdbcOperations jdbcOperationsOverride
    ) {
        return new V999__TestCardDataMigration(
                jsonResource,
                mock(ClassPathResource.class),
                objectMapper,
                manifestOverride,
                jdbcOperationsOverride
        );
    }

    private static CardData[] parseSampleCards() {
        try {
            return FIXTURE_MAPPER.readValue(SAMPLE_CARDS_JSON, CardData[].class);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse sample cards JSON", e);
        }
    }

    private static ClassPathResource stubbedResource(String content) throws IOException {
        final ClassPathResource resource = mock(ClassPathResource.class);
        when(resource.getInputStream())
                .thenReturn(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));
        return resource;
    }

    private static class V999__TestCardDataMigration extends AbstractCardDataMigration {
        private final AssetManifest manifestOverride;
        private final JdbcOperations jdbcOperationsOverride;

        V999__TestCardDataMigration(
                ClassPathResource jsonCardDataLocation,
                ClassPathResource assetManifestLocation,
                ObjectMapper objectMapper,
                AssetManifest manifestOverride,
                JdbcOperations jdbcOperationsOverride
        ) {
            super(jsonCardDataLocation, assetManifestLocation, objectMapper);
            this.manifestOverride = manifestOverride;
            this.jdbcOperationsOverride = jdbcOperationsOverride;
        }

        @Override
        AssetManifest loadManifest(ClassPathResource manifestResource) throws Exception {
            return manifestOverride != null ? manifestOverride : super.loadManifest(manifestResource);
        }

        @Override
        JdbcOperations createJdbcOperations(Connection connection) {
            return jdbcOperationsOverride != null
                    ? jdbcOperationsOverride
                    : super.createJdbcOperations(connection);
        }
    }
}

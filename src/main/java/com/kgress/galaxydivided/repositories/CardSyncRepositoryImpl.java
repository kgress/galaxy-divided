package com.kgress.galaxydivided.repositories;

import com.kgress.galaxydivided.models.data.CardData;
import org.jspecify.annotations.NonNull;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;

public class CardSyncRepositoryImpl implements CardSyncRepository {

    private static final String VARCHAR_SQL_TYPE = "varchar";

    private static final String SELECT_VERSION_SQL = """
            SELECT version FROM card_set_data_version WHERE card_set = ?
            """;

    private static final String UPSERT_VERSION_SQL = """
            INSERT INTO card_set_data_version (card_set, version, created_at, updated_at)
            VALUES (?, ?, NOW(), NOW())
            ON CONFLICT (card_set) DO UPDATE SET
                version = EXCLUDED.version,
                updated_at = NOW()
            """;

    private static final String UPSERT_CARD_SQL = """
            INSERT INTO card (
                card_set, card_type, starter_card, cost, attack, resources, force,
                faction_type, unique_card, card_name, traits, ability_title, ability,
                flavor_text, target_value, reward, hit_points, image_source,
                created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (card_set, card_name) DO UPDATE SET
                card_type = EXCLUDED.card_type,
                starter_card = EXCLUDED.starter_card,
                cost = EXCLUDED.cost,
                attack = EXCLUDED.attack,
                resources = EXCLUDED.resources,
                force = EXCLUDED.force,
                faction_type = EXCLUDED.faction_type,
                unique_card = EXCLUDED.unique_card,
                traits = EXCLUDED.traits,
                ability_title = EXCLUDED.ability_title,
                ability = EXCLUDED.ability,
                flavor_text = EXCLUDED.flavor_text,
                target_value = EXCLUDED.target_value,
                reward = EXCLUDED.reward,
                hit_points = EXCLUDED.hit_points,
                image_source = EXCLUDED.image_source,
                updated_at = NOW()
            WHERE (
                card.card_type, card.starter_card, card.cost, card.attack,
                card.resources, card.force, card.faction_type, card.unique_card,
                card.traits, card.ability_title, card.ability, card.flavor_text,
                card.target_value, card.reward, card.hit_points, card.image_source
            ) IS DISTINCT FROM (
                EXCLUDED.card_type, EXCLUDED.starter_card, EXCLUDED.cost, EXCLUDED.attack,
                EXCLUDED.resources, EXCLUDED.force, EXCLUDED.faction_type, EXCLUDED.unique_card,
                EXCLUDED.traits, EXCLUDED.ability_title, EXCLUDED.ability, EXCLUDED.flavor_text,
                EXCLUDED.target_value, EXCLUDED.reward, EXCLUDED.hit_points, EXCLUDED.image_source
            )
            """;

    private final JdbcTemplate jdbcTemplate;

    public CardSyncRepositoryImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int findSetDataVersion(String cardSetName) {
        final var version = jdbcTemplate.query(
                SELECT_VERSION_SQL,
                rs -> rs.next() ? rs.getInt("version") : 0,
                cardSetName
        );
        return version == null ? 0 : version;
    }

    @Override
    public void upsertSetDataVersion(String cardSetName, int version) {
        jdbcTemplate.update(UPSERT_VERSION_SQL, cardSetName, version);
    }

    @Override
    public void upsertCards(List<CardData> cards, Function<CardData, String> imageSourceResolver) {
        jdbcTemplate.batchUpdate(UPSERT_CARD_SQL, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(@NonNull PreparedStatement ps, int i) throws SQLException {
                CardData card = cards.get(i);
                ps.setString(1, card.cardSet().name());
                ps.setString(2, card.cardType().name());
                ps.setObject(3, card.starterCard());
                ps.setObject(4, card.cost());
                ps.setObject(5, card.attack());
                ps.setObject(6, card.resources());
                ps.setObject(7, card.force());
                ps.setString(8, card.factionType().name());
                ps.setObject(9, card.uniqueCard());
                ps.setString(10, card.cardName());
                ps.setArray(11, toSqlArray(ps.getConnection(), card.traits()));
                ps.setString(12, card.abilityTitle());
                ps.setString(13, card.ability());
                ps.setString(14, card.flavorText());
                ps.setObject(15, card.targetValue());
                ps.setString(16, card.reward());
                ps.setObject(17, card.hitPoints());
                ps.setString(18, imageSourceResolver.apply(card));
            }

            @Override
            public int getBatchSize() {
                return cards.size();
            }
        });
    }

    private Array toSqlArray(Connection connection, List<String> traits) throws SQLException {
        if (traits == null || traits.isEmpty()) {
            return null;
        }
        return connection.createArrayOf(VARCHAR_SQL_TYPE, traits.toArray(String[]::new));
    }
}

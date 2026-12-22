package com.kgress.galaxydivided.models.migration;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public record CardInsert(
        String cardSet,
        String cardType,
        boolean starterCard,
        Integer cost,
        Integer attack,
        Integer resources,
        Integer force,
        String factionType,
        boolean uniqueCard,
        String cardName,
        Array traits,
        String abilityTitle,
        String ability,
        String flavorText,
        Integer targetValue,
        String reward,
        Integer hitPoints,
        String imageSource
) {
    public Object[] toArgs() {
        return new Object[] {
                cardSet,
                cardType,
                starterCard,
                cost,
                attack,
                resources,
                force,
                factionType,
                uniqueCard,
                cardName,
                traits,
                abilityTitle,
                ability,
                flavorText,
                targetValue,
                reward,
                hitPoints,
                imageSource
        };
    }

    public void bindTo(PreparedStatement ps) throws SQLException {
        ps.setString(1, cardSet);
        ps.setString(2, cardType);
        ps.setBoolean(3, starterCard);
        setNullableInt(ps, 4, cost);
        setNullableInt(ps, 5, attack);
        setNullableInt(ps, 6, resources);
        setNullableInt(ps, 7, force);
        ps.setString(8, factionType);
        ps.setBoolean(9, uniqueCard);
        ps.setString(10, cardName);
        if (traits != null) {
            ps.setArray(11, traits);
        } else {
            ps.setNull(11, Types.ARRAY);
        }
        ps.setString(12, abilityTitle);
        ps.setString(13, ability);
        ps.setString(14, flavorText);
        setNullableInt(ps, 15, targetValue);
        ps.setString(16, reward);
        setNullableInt(ps, 17, hitPoints);
        ps.setString(18, imageSource);
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }
}

package com.kgress.galaxydivided.models.data;

import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;

import java.util.List;

/*
    This is used for Flyway migrations to upload JSON data into DB.
 */
public record CardData(
        String cardName,
        FactionType factionType,
        CardType cardType,
        CardSet cardSet,
        Boolean starterCard,
        Boolean uniqueCard,
        Integer hitPoints,
        Integer cost,
        Integer attack,
        Integer resources,
        Integer force,
        List<String> traits,
        String abilityTitle,
        String ability,
        String flavorText,
        Integer targetValue,
        String reward,
        String imageSource
) {
    public CardData {
        starterCard = Boolean.TRUE.equals(starterCard);
        uniqueCard = Boolean.TRUE.equals(uniqueCard);
    }
}

package com.kgress.galaxydivided.models.dto;

import com.kgress.galaxydivided.models.data.CardData;
import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import com.kgress.galaxydivided.resolvers.CardImageUrlResolver;

import java.util.List;

/*
    This is the representation of a "Card" in the game
 */
public record CardDTO(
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
        String imageUrl,
        String cardBackUrl
) {
    public CardDTO {
        starterCard = Boolean.TRUE.equals(starterCard);
        uniqueCard = Boolean.TRUE.equals(uniqueCard);
    }

    public static CardDTO from(
            CardData card,
            String cardBackImageSource,
            CardImageUrlResolver resolver
    ) {
        return new CardDTO(
                card.cardName(),
                card.factionType(),
                card.cardType(),
                card.cardSet(),
                card.starterCard(),
                card.uniqueCard(),
                card.hitPoints(),
                card.cost(),
                card.attack(),
                card.resources(),
                card.force(),
                card.traits(),
                card.abilityTitle(),
                card.ability(),
                card.flavorText(),
                card.targetValue(),
                card.reward(),
                resolver.resolveAssetUrl(card.imageSource()),
                resolver.resolveAssetUrl(cardBackImageSource)
        );
    }
}

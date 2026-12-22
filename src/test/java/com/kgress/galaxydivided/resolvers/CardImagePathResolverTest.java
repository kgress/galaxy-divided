package com.kgress.galaxydivided.resolvers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kgress.galaxydivided.models.data.CardData;
import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CardImagePathResolverTest {

    private CardImagePathResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new CardImagePathResolver();
    }

    @Test
    void resolveImageSource_resolvesBaseCardPath() {
        CardData card = testCardData(
                "Lothal",
                FactionType.REBEL,
                CardType.BASE,
                CardSet.CORE_SET,
                false
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result).isEqualTo("images/cards/core-set/rebel-bases/lothal.webp");
    }

    @Test
    void resolveImageSource_resolvesStarterUnitCardPath() {
        CardData card = testCardData(
                "X-Wing",
                FactionType.REBEL,
                CardType.UNIT,
                CardSet.CORE_SET,
                true
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result).isEqualTo("images/cards/core-set/rebel-starter/x-wing.webp");
    }

    @Test
    void resolveImageSource_resolvesGalaxyDeckUnitCardPath() {
        CardData card = testCardData(
                "Boba Fett",
                FactionType.NEUTRAL,
                CardType.UNIT,
                CardSet.CORE_SET,
                false
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result).isEqualTo("images/cards/core-set/neutral-galaxy-deck/boba-fett.webp");
    }

    @Test
    void resolveImageSource_resolvesStarterCapitalShipCardPath() {
        CardData card = testCardData(
                "Home One",
                FactionType.REBEL,
                CardType.CAPITAL_SHIP,
                CardSet.CORE_SET,
                true
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result).isEqualTo("images/cards/core-set/rebel-starter/home-one.webp");
    }

    @Test
    void resolveImageSource_resolvesGalaxyDeckCapitalShipCardPath() {
        CardData card = testCardData(
                "Executor",
                FactionType.EMPIRE,
                CardType.CAPITAL_SHIP,
                CardSet.CORE_SET,
                false
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result).isEqualTo("images/cards/core-set/empire-galaxy-deck/executor.webp");
    }

    @Test
    void resolveImageSource_treatsNullStarterCardAsGalaxyDeck() {
        CardData card = mock(CardData.class);
        when(card.cardName()).thenReturn("Star Destroyer");
        when(card.factionType()).thenReturn(FactionType.EMPIRE);
        when(card.cardType()).thenReturn(CardType.CAPITAL_SHIP);
        when(card.cardSet()).thenReturn(CardSet.CORE_SET);
        when(card.starterCard()).thenReturn(null);

        String result = resolver.resolveImageSource(card);

        assertThat(result).isEqualTo("images/cards/core-set/empire-galaxy-deck/star-destroyer.webp");
    }

    @Test
    void resolveImageSource_usesSpecialNestedPathForOuterRimPilot() {
        CardData card = testCardData(
                "Outer Rim Pilot",
                FactionType.NEUTRAL,
                CardType.UNIT,
                CardSet.CORE_SET,
                false
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/outer-rim-pilot/outer-rim-pilot.webp");
    }

    @Test
    void resolveImageSource_stripsStraightAndCurlyApostrophes() {
        CardData card = testCardData(
                "Han's / Han’s Millennium Falcon",
                FactionType.NEUTRAL,
                CardType.UNIT,
                CardSet.CORE_SET,
                false
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/neutral-galaxy-deck/hans-hans-millennium-falcon.webp");
    }

    @Test
    void resolveImageSource_collapsesPunctuationAndTrimsEdgeHyphens() {
        CardData card = testCardData(
                "  --Droid, Mk. II!!  ",
                FactionType.NEUTRAL,
                CardType.UNIT,
                CardSet.CORE_SET,
                false
        );

        String result = resolver.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/neutral-galaxy-deck/droid-mk-ii.webp");
    }

    @Test
    void resolveImageSource_throwsNullPointerExceptionWhenCardIsNull() {
        assertThatThrownBy(() -> resolver.resolveImageSource(null))
                .isInstanceOf(NullPointerException.class);
    }

    private static CardData testCardData(
            String cardName,
            FactionType factionType,
            CardType cardType,
            CardSet cardSet,
            Boolean starterCard
    ) {
        return new CardData(
                cardName,
                factionType,
                cardType,
                cardSet,
                starterCard,
                false,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}

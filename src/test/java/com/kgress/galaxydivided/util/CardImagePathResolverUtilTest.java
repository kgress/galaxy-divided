package com.kgress.galaxydivided.util;

import com.kgress.galaxydivided.models.data.CardData;
import com.kgress.galaxydivided.models.enums.CardSet;
import com.kgress.galaxydivided.models.enums.CardType;
import com.kgress.galaxydivided.models.enums.FactionType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardImagePathResolverUtilTest {

    private static CardData card(
            String name,
            CardSet set,
            CardType type,
            FactionType faction,
            Boolean starterCard
    ) {
        return new CardData(
                name,
                faction,
                type,
                set,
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

    @Test
    void resolveImageSource_resolvesBaseCardPath() {
        CardData card = card("Lothal Command", CardSet.CORE_SET, CardType.BASE, FactionType.REBEL, false);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/rebel-bases/lothal-command.webp");
    }

    @Test
    void resolveImageSource_resolvesStarterUnitCard() {
        CardData card = card("Luke Skywalker", CardSet.CORE_SET, CardType.UNIT, FactionType.REBEL, true);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/rebel-starter/luke-skywalker.webp");
    }

    @Test
    void resolveImageSource_resolvesGalaxyDeckUnitCard() {
        CardData card = card("Corellian Corvettes", CardSet.CORE_SET, CardType.UNIT, FactionType.REBEL, false);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/rebel-galaxy-deck/corellian-corvettes.webp");
    }

    @Test
    void resolveImageSource_resolvesStarterCapitalShipCard() {
        CardData card = card("Home One", CardSet.CORE_SET, CardType.CAPITAL_SHIP, FactionType.REBEL, true);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/rebel-starter/home-one.webp");
    }

    @Test
    void resolveImageSource_resolvesGalaxyDeckCapitalShipCard() {
        CardData card = card("Executor", CardSet.CORE_SET, CardType.CAPITAL_SHIP, FactionType.EMPIRE, false);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/empire-galaxy-deck/executor.webp");
    }

    @Test
    void resolveImageSource_treatsNullStarterFlagAsGalaxyDeck() {
        CardData card = card("Blockade Runner", CardSet.CORE_SET, CardType.UNIT, FactionType.NEUTRAL, null);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/neutral-galaxy-deck/blockade-runner.webp");
    }

    @Test
    void resolveImageSource_appliesOuterRimPilotException() {
        CardData card = card("Outer Rim Pilot", CardSet.CORE_SET, CardType.UNIT, FactionType.NEUTRAL, false);

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/outer-rim-pilot/outer-rim-pilot.webp");
    }

    @Test
    void resolveImageSource_normalizesApostrophesAndPunctuationInSlug() {
        CardData card = card(
                "Han Solo's / Millennium Falcon!",
                CardSet.CORE_SET,
                CardType.CAPITAL_SHIP,
                FactionType.REBEL,
                false
        );

        String result = CardImagePathResolverUtil.resolveImageSource(card);

        assertThat(result)
                .isEqualTo("images/cards/core-set/rebel-galaxy-deck/han-solos-millennium-falcon.webp");
    }

    @Test
    void resolveImageSource_throwsOnNullCard() {
        assertThatThrownBy(() -> CardImagePathResolverUtil.resolveImageSource(null))
                .isInstanceOf(NullPointerException.class);
    }
}

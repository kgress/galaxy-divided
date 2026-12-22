package com.kgress.galaxydivided.resolvers;

import com.kgress.galaxydivided.models.data.CardData;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Used during upserting to programmatically build the full image path for an image asset into the image-source field
 */
@Component
public class CardImagePathResolver {

    private static final String BASE_PATH = "images/cards";
    private static final String EXTENSION = ".webp";
    private static final String OUTER_RIM_PILOT_SLUG = "outer-rim-pilot";

    public String resolveImageSource(CardData card) {
        final var cardSlug = toSlug(card.cardName());
        final var setSlug = toEnumSlug(card.cardSet().name());
        final var factionSlug = toEnumSlug(card.factionType().name());
        final var folder = resolveFolder(card, factionSlug);

        // One off exception for outer rim pilot since it has it's on key (doesn't live in neutral galaxy deck)
        if (OUTER_RIM_PILOT_SLUG.equals(cardSlug)) {
            return String.join(
                    "/",
                    BASE_PATH,
                    setSlug,
                    OUTER_RIM_PILOT_SLUG,
                    OUTER_RIM_PILOT_SLUG + EXTENSION
            );
        }

        return String.join("/", BASE_PATH, setSlug, folder, cardSlug + EXTENSION);
    }

    private String resolveFolder(CardData card, String factionSlug) {
        return switch (card.cardType()) {
            case BASE -> factionSlug + "-bases";
            case CAPITAL_SHIP, UNIT -> Boolean.TRUE.equals(card.starterCard())
                    ? factionSlug + "-starter"
                    : factionSlug + "-galaxy-deck";
        };
    }

    private String toEnumSlug(String enumName) {
        return enumName.toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private String toSlug(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("['’]", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
}

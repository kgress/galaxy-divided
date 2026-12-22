package com.kgress.galaxydivided.models.data;

import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Index of S3/CloudFront object keys loaded from a classpath manifest file
 * (one key per line), used to resolve {@code image_source} values during seeding.
 */
public record AssetManifest(
        Map<String, String> bySetAndSlug,
        Map<String, List<String>> bySlug
) {
    private static final String WEBP_EXTENSION = ".webp";

    /**
     * Loads and indexes a manifest resource containing one object key per line.
     *
     * @param resource classpath resource listing S3 object keys
     * @return indexed manifest ready for card lookups
     * @throws Exception if reading the resource fails or duplicate set/slug keys exist
     */
    public static AssetManifest fromResource(ClassPathResource resource) throws Exception {
        Map<String, String> bySetAndSlug = new HashMap<>();
        Map<String, List<String>> bySlug = new HashMap<>();

        try (var reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                String key = line.trim();
                if (key.isEmpty() || key.startsWith("#")) {
                    continue;
                }

                final var fileName = key.substring(key.lastIndexOf('/') + 1);
                final var slug = fileName.endsWith(WEBP_EXTENSION)
                        ? fileName.substring(0, fileName.length() - WEBP_EXTENSION.length())
                        : fileName;

                String[] parts = key.split("/");
                if (parts.length >= 4) {
                    String setSlug = parts[2];
                    String lookupKey = setSlug + ":" + slug;
                    String previous = bySetAndSlug.putIfAbsent(lookupKey, key);
                    if (previous != null && !previous.equals(key)) {
                        throw new IllegalStateException(
                                "Duplicate manifest key for " + lookupKey + ": " + previous + " vs " + key
                        );
                    }
                }

                bySlug.computeIfAbsent(slug, k -> new ArrayList<>()).add(key);
            }
        }

        return new AssetManifest(bySetAndSlug, bySlug);
    }

    private static String toSlug(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("['’]", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }

    /**
     * Resolves the manifest key for a card by set and slug, falling back to a
     * globally unique slug match before failing fast.
     *
     * @param card card seed record to resolve
     * @return matching object key from the manifest
     */
    public String resolveImageSource(CardData card) {
        String setSlug = toSlug(card.cardSet().name());
        String cardSlug = toSlug(card.cardName());
        String lookupKey = setSlug + ":" + cardSlug;

        String match = bySetAndSlug.get(lookupKey);
        if (match != null) {
            return match;
        }

        List<String> slugMatches = bySlug.get(cardSlug);
        if (slugMatches != null && slugMatches.size() == 1) {
            return slugMatches.getFirst();
        }

        throw new IllegalStateException(
                "No unique asset manifest entry found for card '" + card.cardName()
                        + "' (" + lookupKey + ")"
        );
    }
}

package com.kgress.galaxydivided.resolvers;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardImageUrlResolverTest {

    private static AssetProperties sampleProperties(
            boolean syncEnabled
    ) {
        return new AssetProperties(
                "https://cdn.example.com",
                ".local-assets",
                ".local-card-data",
                "manifests/v1.json",
                syncEnabled,
                "us-east-2",
                "test-assets-bucket"
        );
    }

    @Test
    void resolveImageSourceBaseUrl_usesLocalhostAndLocalDir_whenSyncEnabled() {
        AssetProperties properties = sampleProperties(true);
        CardImageUrlResolver resolver = new CardImageUrlResolver(properties);

        String result = resolver.resolveImageSourceBaseUrl();

        assertThat(result).isEqualTo("http://localhost:8080/.local-assets/");
    }

    @Test
    void resolveImageSourceBaseUrl_usesRemoteBaseUrl_whenSyncDisabled() {
        AssetProperties properties = sampleProperties(false);
        CardImageUrlResolver resolver = new CardImageUrlResolver(properties);

        String result = resolver.resolveImageSourceBaseUrl();

        assertThat(result).isEqualTo("https://cdn.example.com/");
    }

    @Test
    void resolveAssetUrl_appendsImageSourceToLocalBaseUrl_whenSyncEnabled() {
        AssetProperties properties = sampleProperties(true);
        CardImageUrlResolver resolver = new CardImageUrlResolver(properties);

        String result = resolver.resolveAssetUrl("images/cards/core-set/rebel-bases/lothal.webp");

        assertThat(result)
                .isEqualTo("http://localhost:8080/.local-assets/images/cards/core-set/rebel-bases/lothal.webp");
    }

    @Test
    void resolveAssetUrl_appendsImageSourceToRemoteBaseUrl_whenSyncDisabled() {
        AssetProperties properties = sampleProperties(false);
        CardImageUrlResolver resolver = new CardImageUrlResolver(properties);

        String result = resolver.resolveAssetUrl("images/cards/core-set/rebel-bases/lothal.webp");

        assertThat(result)
                .isEqualTo("https://cdn.example.com/images/cards/core-set/rebel-bases/lothal.webp");
    }

    @Test
    void buildAssetUri_joinsCleanBaseUrlAndKey() {
        CardImageUrlResolver resolver = new CardImageUrlResolver(
                sampleProperties(false)
        );

        URI result = resolver.buildAssetUri(
                "https://cdn.example.com",
                "images/cards/core-set/rebel-starter/x-wing.webp"
        );

        assertThat(result)
                .isEqualTo(URI.create("https://cdn.example.com/images/cards/core-set/rebel-starter/x-wing.webp"));
    }

    @Test
    void buildAssetUri_stripsMultipleTrailingSlashesFromBaseAndLeadingSlashesFromKey() {
        CardImageUrlResolver resolver = new CardImageUrlResolver(
                sampleProperties(false)
        );

        URI result = resolver.buildAssetUri(
                "https://cdn.example.com///",
                "///images/cards/core-set/rebel-starter/x-wing.webp"
        );

        assertThat(result)
                .isEqualTo(URI.create("https://cdn.example.com/images/cards/core-set/rebel-starter/x-wing.webp"));
    }

    @Test
    void buildAssetUri_throwsNullPointerException_whenBaseOrKeyIsNull() {
        CardImageUrlResolver resolver = new CardImageUrlResolver(
                sampleProperties(false)
        );

        assertThatThrownBy(() -> resolver.buildAssetUri(null, "images/card.webp"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> resolver.buildAssetUri("https://cdn.example.com", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void buildAssetUri_throwsIllegalArgumentException_whenResultIsInvalidUri() {
        CardImageUrlResolver resolver = new CardImageUrlResolver(
                sampleProperties(false)
        );

        assertThatThrownBy(() -> resolver.buildAssetUri("https://cdn.example.com", "invalid key with spaces.webp"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

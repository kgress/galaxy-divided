package com.kgress.galaxydivided;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

class CardImageUrlResolverTest {

    private static final String REMOTE_BASE_URL = "https://cdn.test.com";
    private static final String LOCAL_DIR = ".local-assets";
    private static final String MANIFEST_LOCATION = "asset-manifest.txt";

    private static final AssetProperties ASSET_PROPERTIES =
            new AssetProperties(REMOTE_BASE_URL, LOCAL_DIR, MANIFEST_LOCATION);

    @Test
    void resolveImageSourceBaseUrl_returnsRemoteBaseWithTrailingSlashInProd() {
        assertThat(prodResolver().resolveImageSourceBaseUrl()).isEqualTo(REMOTE_BASE_URL + "/");
    }

    @Test
    void resolveImageSourceBaseUrl_returnsLocalDirWithLeadingAndTrailingSlashWhenNotProd() {
        assertThat(localResolver().resolveImageSourceBaseUrl()).isEqualTo("/" + LOCAL_DIR + "/");
    }

    @Test
    void resolveCardFrontUrl_buildsLocalUrlForSingleSegment() {
        assertThat(localResolver().resolveCardFrontUrl("luke.webp"))
                .isEqualTo("/" + LOCAL_DIR + "/luke.webp");
    }

    @Test
    void resolveCardFrontUrl_buildsRemoteUrlForNestedPathInProd() {
        assertThat(prodResolver().resolveCardFrontUrl("images/cards/core-set/luke.webp"))
                .isEqualTo(REMOTE_BASE_URL + "/images/cards/core-set/luke.webp");
    }

    @Test
    void resolveCardBackUrl_buildsLocalUrlForNestedPathWhenNotProd() {
        assertThat(localResolver().resolveCardBackUrl("images/backs/imperial.webp"))
                .isEqualTo("/" + LOCAL_DIR + "/images/backs/imperial.webp");
    }

    @Test
    void resolveCardBackUrl_buildsRemoteUrlInProd() {
        assertThat(prodResolver().resolveCardBackUrl("images/backs/imperial.webp"))
                .isEqualTo(REMOTE_BASE_URL + "/images/backs/imperial.webp");
    }

    @Test
    void resolveCardFrontUrl_throwsWhenImageSourceIsNull() {
        assertThatThrownBy(() -> localResolver().resolveCardFrontUrl(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("imageSource must not be blank");
    }

    @Test
    void resolveCardFrontUrl_throwsWhenImageSourceIsBlank() {
        assertThatThrownBy(() -> localResolver().resolveCardFrontUrl("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("imageSource must not be blank");
    }

    @Test
    void resolveCardBackUrl_throwsWhenImageSourceIsEmpty() {
        assertThatThrownBy(() -> prodResolver().resolveCardBackUrl(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("imageSource must not be blank");
    }

    private static CardImageUrlResolver prodResolver() {
        return new CardImageUrlResolver(ASSET_PROPERTIES, mockEnvironment(true));
    }

    private static CardImageUrlResolver localResolver() {
        return new CardImageUrlResolver(ASSET_PROPERTIES, mockEnvironment(false));
    }

    private static Environment mockEnvironment(boolean isProd) {
        final Environment environment = mock(Environment.class);
        when(environment.acceptsProfiles(any(Profiles.class))).thenReturn(isProd);
        return environment;
    }
}

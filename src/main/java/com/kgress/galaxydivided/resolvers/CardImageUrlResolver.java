package com.kgress.galaxydivided.resolvers;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class CardImageUrlResolver {

    private static final String LOCAL_BASE_URL = "http://localhost:8080";
    private final String baseUrl;

    public CardImageUrlResolver(AssetProperties assetProperties) {
        this.baseUrl = resolveBaseUrl(assetProperties);
    }

    public String resolveImageSourceBaseUrl() {
        return baseUrl + "/";
    }

    private String resolveBaseUrl(AssetProperties assetProperties) {
        if (assetProperties.syncEnabled()) {
            final var localDir = assetProperties.localDir();
            return LOCAL_BASE_URL + "/" + localDir;
        }
        return assetProperties.imageRemoteBaseUrl();
    }

    public String resolveAssetUrl(String imageSource) {
        return resolveImageSourceBaseUrl() + imageSource;
    }

    public URI buildAssetUri(String cdnBaseUrl, String key) {
        final var normalizedBase = cdnBaseUrl.replaceAll("/+$", "");
        final var normalizedKey = key.replaceAll("^/+", "");
        return URI.create(normalizedBase + "/" + normalizedKey);
    }
}

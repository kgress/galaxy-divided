package com.kgress.galaxydivided;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class CardImageUrlResolver {

    private final String baseUrl;

    public CardImageUrlResolver(AssetProperties assetProperties, Environment environment) {
        this.baseUrl = environment.acceptsProfiles(Profiles.of("prod"))
                ? assetProperties.remoteBaseUrl()
                : "/" + assetProperties.localDir();
    }

    public String resolveImageSourceBaseUrl() {
        return baseUrl + "/";
    }

    public String resolveCardFrontUrl(String imageSource) {
        return buildAssetUrl(imageSource);
    }

    public String resolveCardBackUrl(String imageSource) {
        return buildAssetUrl(imageSource);
    }

    private String buildAssetUrl(String imageSource) {
        if (imageSource == null || imageSource.isBlank()) {
            throw new IllegalArgumentException("imageSource must not be blank");
        }

        return UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment(imageSource.split("/"))
                .build()
                .toUriString();
    }
}

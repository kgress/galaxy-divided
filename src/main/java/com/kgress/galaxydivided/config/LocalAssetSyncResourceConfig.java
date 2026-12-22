package com.kgress.galaxydivided.config;

import com.kgress.galaxydivided.AssetPathUtil;
import com.kgress.galaxydivided.models.annotations.ConditionalOnLocalAssetSync;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnLocalAssetSync
public class LocalAssetSyncResourceConfig implements WebMvcConfigurer {

    private final AssetProperties assetProperties;

    public LocalAssetSyncResourceConfig(AssetProperties assetProperties) {
        this.assetProperties = assetProperties;
    }

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        final var pathAsString = AssetPathUtil.resolveLocalDirUri(assetProperties.localDir());
        final var localAssetPath = "/.local-assets/**";
        registry.addResourceHandler(localAssetPath)
                .addResourceLocations(pathAsString);
    }
}
package com.kgress.galaxydivided.config;

import com.kgress.galaxydivided.models.annotations.ConditionalOnLocalAssetSync;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import com.kgress.galaxydivided.util.AssetFileUtil;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnLocalAssetSync
public class LocalAssetSyncResourceConfig implements WebMvcConfigurer {

    private final static String LOCAL_ASSET_PATH = "/.local-assets/**";
    private final AssetProperties assetProperties;

    public LocalAssetSyncResourceConfig(@NonNull AssetProperties assetProperties) {
        this.assetProperties = assetProperties;
    }

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        final var pathAsString = AssetFileUtil.resolveLocalDirUri(assetProperties.localDir());
        registry.addResourceHandler(LOCAL_ASSET_PATH)
                .addResourceLocations(pathAsString);
    }
}
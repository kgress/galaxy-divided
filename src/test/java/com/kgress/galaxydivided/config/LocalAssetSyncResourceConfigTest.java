package com.kgress.galaxydivided.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.kgress.galaxydivided.AssetPathUtil;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

@ExtendWith(MockitoExtension.class)
class LocalAssetSyncResourceConfigTest {

    @Test
    void addResourceHandlers_registersLocalAssetPatternAndResolvedUri() {
        final var localAssetsRootDir = ".local-assets";

        final var assetProperties = mock(AssetProperties.class);
        when(assetProperties.localDir()).thenReturn(localAssetsRootDir);

        final var registry = mock(ResourceHandlerRegistry.class);
        final var registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler("/.local-assets/**")).thenReturn(registration);

        final var resolvedUri = "file:/tmp/galaxy-divided/.local-assets/";

        try (MockedStatic<AssetPathUtil> assetPathUtil = Mockito.mockStatic(AssetPathUtil.class)) {
            assetPathUtil.when(() -> AssetPathUtil.resolveLocalDirUri(localAssetsRootDir))
                    .thenReturn(resolvedUri);

            final var config = new LocalAssetSyncResourceConfig(assetProperties);
            config.addResourceHandlers(registry);

            verify(registry).addResourceHandler("/.local-assets/**");
            verify(registration).addResourceLocations(resolvedUri);
            verifyNoMoreInteractions(registry, registration);
        }
    }

    @Test
    void profileAnnotation_isActiveWhenNotProd() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("dev");
            context.registerBean(AssetProperties.class, () -> mock(AssetProperties.class));
            context.register(LocalAssetSyncResourceConfig.class);
            context.refresh();

            assertThat(context.getBeansOfType(LocalAssetSyncResourceConfig.class)).hasSize(1);
        }
    }

    @Test
    void profileAnnotation_isExcludedWhenProd() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("prod");
            context.registerBean(AssetProperties.class, () -> mock(AssetProperties.class));
            context.register(LocalAssetSyncResourceConfig.class);
            context.refresh();

            assertThat(context.getBeansOfType(LocalAssetSyncResourceConfig.class)).isEmpty();
        }
    }
}

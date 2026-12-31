package com.kgress.galaxydivided.config;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import com.kgress.galaxydivided.util.AssetFileUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocalAssetSyncResourceConfigTest {

    private static final String[] REQUIRED_ASSET_PROPS = {
            "galaxydivided.assets.image-remote-base-url=https://cdn.example.com",
            "galaxydivided.assets.local-dir=/tmp/galaxydivided-assets",
            "galaxydivided.assets.card-data-dir=/tmp/galaxydivided-card-data",
            "galaxydivided.assets.manifest-key=manifests/v1.json",
            "galaxydivided.assets.s3-bucket=test-s3-bucket"
    };

    @Mock
    private ResourceHandlerRegistry registry;

    @Mock
    private ResourceHandlerRegistration registration;

    private static AssetProperties sampleProperties(String localDir) {
        return new AssetProperties(
                "https://cdn.example.com",
                localDir,
                "/tmp/galaxydivided-card-data",
                "manifests/v1.json",
                true,
                "us-east-2",
                "test-s3-bucket"
        );
    }

    @Test
    void addResourceHandlers_registersLocalAssetsPathWithResolvedUri() {
        String localDir = "/tmp/galaxydivided-assets";
        String expectedUri = "file:/tmp/galaxydivided-assets/";
        AssetProperties properties = sampleProperties(localDir);

        when(registry.addResourceHandler("/.local-assets/**")).thenReturn(registration);

        try (MockedStatic<AssetFileUtil> assetPathUtil = mockStatic(AssetFileUtil.class)) {
            assetPathUtil.when(() -> AssetFileUtil.resolveLocalDirUri(localDir))
                    .thenReturn(expectedUri);

            LocalAssetSyncResourceConfig config = new LocalAssetSyncResourceConfig(properties);
            config.addResourceHandlers(registry);

            assetPathUtil.verify(() -> AssetFileUtil.resolveLocalDirUri(localDir));
            verify(registry).addResourceHandler("/.local-assets/**");
            verify(registration).addResourceLocations(expectedUri);
            verifyNoMoreInteractions(registry, registration);
        }
    }

    @Test
    void addResourceHandlers_handlesNullLocalDirWhenResolverReturnsFallback() {
        AssetProperties properties = mock(AssetProperties.class);
        when(properties.localDir()).thenReturn(null);
        when(registry.addResourceHandler("/.local-assets/**")).thenReturn(registration);

        try (MockedStatic<AssetFileUtil> assetPathUtil = mockStatic(AssetFileUtil.class)) {
            assetPathUtil.when(() -> AssetFileUtil.resolveLocalDirUri(null))
                    .thenReturn("file:./.local-assets/");

            LocalAssetSyncResourceConfig config = new LocalAssetSyncResourceConfig(properties);
            config.addResourceHandlers(registry);

            verify(registration).addResourceLocations("file:./.local-assets/");
        }
    }

    @Test
    void contextLoadsBean_whenLocalAssetSyncIsEnabled() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(TestPropertiesConfig.class, LocalAssetSyncResourceConfig.class)
                .withPropertyValues(REQUIRED_ASSET_PROPS)
                .withPropertyValues("galaxydivided.assets.sync-enabled=true");

        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(LocalAssetSyncResourceConfig.class);

            AssetProperties props = context.getBean(AssetProperties.class);
            assertThat(props.localDir()).isEqualTo("/tmp/galaxydivided-assets");
            assertThat(props.s3Region()).isEqualTo("us-east-2");
            assertThat(props.syncEnabled()).isTrue();
        });
    }

    @Test
    void contextSkipsBean_whenLocalAssetSyncIsDisabled() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(TestPropertiesConfig.class, LocalAssetSyncResourceConfig.class)
                .withPropertyValues(REQUIRED_ASSET_PROPS)
                .withPropertyValues("galaxydivided.assets.sync-enabled=false");

        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(LocalAssetSyncResourceConfig.class);
        });
    }

    @Test
    void contextSkipsBean_whenPropertyIsMissing() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(TestPropertiesConfig.class, LocalAssetSyncResourceConfig.class)
                .withPropertyValues(REQUIRED_ASSET_PROPS);

        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(LocalAssetSyncResourceConfig.class);
        });
    }

    @Test
    void contextFails_whenRequiredAssetPropertyIsBlank() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(TestPropertiesConfig.class, LocalAssetSyncResourceConfig.class)
                .withPropertyValues(
                        "galaxydivided.assets.image-remote-base-url=https://cdn.example.com",
                        "galaxydivided.assets.local-dir=",
                        "galaxydivided.assets.card-data-dir=/tmp/galaxydivided-card-data",
                        "galaxydivided.assets.manifest-key=manifests/v1.json",
                        "galaxydivided.assets.s3-bucket=test-s3-bucket",
                        "galaxydivided.assets.sync-enabled=true"
                );

        contextRunner.run(context -> assertThat(context).hasFailed());
    }

    @EnableConfigurationProperties(AssetProperties.class)
    static class TestPropertiesConfig {
    }
}

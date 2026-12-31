package com.kgress.galaxydivided.config;

import com.kgress.galaxydivided.models.annotations.ConditionalOnLocalAssetSync;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration
public class S3Config {

    @Bean(destroyMethod = "close")
    @ConditionalOnLocalAssetSync
    public S3Client s3Client(AssetProperties properties) {
        return S3Client.builder()
                .region(Region.of(properties.s3Region()))
                .credentialsProvider(DefaultCredentialsProvider.builder().build())
                .build();
    }
}

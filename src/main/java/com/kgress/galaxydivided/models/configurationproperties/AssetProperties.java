package com.kgress.galaxydivided.models.configurationproperties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "galaxydivided.assets")
public record AssetProperties(
        @NotBlank String imageRemoteBaseUrl,
        @NotBlank String localDir,
        @NotBlank String cardDataDir,
        @NotBlank String manifestKey,
        @DefaultValue("false") boolean syncEnabled,
        @DefaultValue("us-east-2") String s3Region,
        @NotBlank String s3Bucket
) {
}

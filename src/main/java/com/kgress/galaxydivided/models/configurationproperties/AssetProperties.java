package com.kgress.galaxydivided.models.configurationproperties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "galaxydivided.assets")
public record AssetProperties(
        @NotBlank String remoteBaseUrl,
        @NotBlank String localDir,
        @NotBlank String manifestLocation
) {
}

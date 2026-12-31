package com.kgress.galaxydivided;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableJpaRepositories
@EnableConfigurationProperties(AssetProperties.class)
public class GalaxyDividedApplication {

    public static void main(String[] args) {
        SpringApplication.run(GalaxyDividedApplication.class, args);
    }
}

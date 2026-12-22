package com.kgress.galaxydivided.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class LocalAssetHttpClientConfig {

    private static final Duration TEN_SECONDS = Duration.ofSeconds(10);

    @Bean
    public HttpClient assetHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(TEN_SECONDS)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }
}

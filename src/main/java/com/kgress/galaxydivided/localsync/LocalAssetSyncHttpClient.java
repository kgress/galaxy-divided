package com.kgress.galaxydivided.localsync;

import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
public class LocalAssetSyncHttpClient {

    private static final String USER_AGENT = "GalaxyDivided-LocalAssetSync/1.0";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final AssetProperties assetProperties;
    private final HttpClient httpClient;

    public LocalAssetSyncHttpClient(AssetProperties assetProperties, HttpClient httpClient) {
        this.assetProperties = assetProperties;
        this.httpClient = httpClient;
    }

    public boolean downloadAsset(String relativePath, Path tempTarget) throws IOException, InterruptedException {
        final var sourceUri = buildSourceUri(relativePath);
        final var parentDir = tempTarget.getParent();
        if (parentDir != null) {
            Files.createDirectories(parentDir);
        }

        final var request = HttpRequest.newBuilder(sourceUri)
                .header("User-Agent", USER_AGENT)
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();

        final var responseBodyHandler = HttpResponse.BodyHandlers.ofFile(tempTarget);
        final var response = httpClient.send(request, responseBodyHandler);
        final int statusCode = response.statusCode();
        if (statusCode != 200) {
            Files.deleteIfExists(tempTarget);
            if (statusCode == 404) {
                return false;
            }
            throw new IOException(
                    "Unexpected HTTP status " + statusCode + " downloading '" + relativePath + "' from " + sourceUri);
        }

        return true;
    }

    private URI buildSourceUri(String relativePath) throws IOException {
        final var rawUrl = assetProperties.remoteBaseUrl() + "/" + relativePath;
        try {
            return URI.create(rawUrl);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid asset URI built from '" + rawUrl + "'", ex);
        }
    }
}

package com.kgress.galaxydivided.httpclient;

import com.kgress.galaxydivided.resolvers.CardImageUrlResolver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

@Slf4j
@Component
public class CloudFrontAssetClient {

    public static final String TEMP_PREFIX = ".download-";
    public static final String TEMP_SUFFIX = ".part";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final CardImageUrlResolver cardImageUrlResolver;

    public CloudFrontAssetClient(CardImageUrlResolver cardImageUrlResolver) {
        this.cardImageUrlResolver = cardImageUrlResolver;
    }

    public boolean isTempFile(Path path) {
        final var name = path.getFileName().toString();
        return name.startsWith(TEMP_PREFIX) && name.endsWith(TEMP_SUFFIX);
    }

    public boolean matchesRemoteMetadata(String cdnBaseUrl, String key, Path targetFile)
            throws IOException, InterruptedException {
        final var remote = fetchRemoteMetadata(cdnBaseUrl, key);
        final var localSize = Files.size(targetFile);

        if (remote.contentLength() >= 0 && localSize != remote.contentLength()) {
            log.debug("Asset size mismatch for {} (local={}, remote={})", key, localSize, remote.contentLength());
            return false;
        }

        // Single-part S3 ETags are hex MD5s. Multipart ETags contain '-' (e.g., "<hash>-2")
        // and weak CloudFront ETags start with W/
        if (remote.etag() != null && !remote.etag().contains("-") && remote.etag().length() == 32) {
            final var localMd5 = computeMd5Hex(targetFile);
            if (!remote.etag().equalsIgnoreCase(localMd5)) {
                log.debug("Asset ETag/MD5 mismatch for {} (local={}, remote={})", key, localMd5, remote.etag());
                return false;
            }
        }

        return true;
    }

    public void downloadAndWriteAtomically(String cdnBaseUrl, String key, Path target)
            throws IOException, InterruptedException {
        final var uri = cardImageUrlResolver.buildAssetUri(cdnBaseUrl, key);
        final var parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        final var tempFile = Files.createTempFile(parent, TEMP_PREFIX, TEMP_SUFFIX);
        try {
            final var request = HttpRequest.newBuilder(uri)
                    .GET()
                    .timeout(Duration.ofSeconds(30))
                    .build();

            final var response = httpClient.send(request, HttpResponse.BodyHandlers.ofFile(tempFile));
            requireSuccessStatus(response.statusCode(), uri, "GET");

            try {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private RemoteMetadata fetchRemoteMetadata(String cdnBaseUrl, String key)
            throws IOException, InterruptedException {
        final var uri = cardImageUrlResolver.buildAssetUri(cdnBaseUrl, key);
        final var request = HttpRequest.newBuilder(uri)
                .method("HEAD", HttpRequest.BodyPublishers.noBody())
                .timeout(Duration.ofSeconds(15))
                .build();

        final var response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        requireSuccessStatus(response.statusCode(), uri, "HEAD");

        final var contentLength = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
        final var etag = response.headers().firstValue("ETag")
                .map(raw -> raw.replaceFirst("^(?i)W/", "").replace("\"", "").trim())
                .filter(s -> !s.isEmpty())
                .orElse(null);

        return new RemoteMetadata(contentLength, etag);
    }

    private void requireSuccessStatus(int statusCode, URI uri, String method) throws IOException {
        if (statusCode < 200 || statusCode >= 300) {
            throw new IOException("CloudFront " + method + " returned HTTP " + statusCode + " for " + uri);
        }
    }

    private String computeMd5Hex(Path file) throws IOException {
        try {
            final var md5 = MessageDigest.getInstance("MD5");
            try (InputStream in = Files.newInputStream(file);
                 DigestInputStream dis = new DigestInputStream(in, md5)) {
                dis.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(md5.digest());
        } catch (Exception e) {
            throw new IOException("Failed to compute MD5 for " + file, e);
        }
    }

    private record RemoteMetadata(long contentLength, String etag) {
    }
}

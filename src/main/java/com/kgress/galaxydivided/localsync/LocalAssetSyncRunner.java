package com.kgress.galaxydivided.localsync;

import com.kgress.galaxydivided.AssetPathUtil;
import com.kgress.galaxydivided.models.configurationproperties.AssetProperties;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
@Profile("!prod")
@Slf4j
public class LocalAssetSyncRunner {

    private final String manifestLocation;
    private final LocalAssetSyncHttpClient localAssetSyncHttpClient;
    private final Path localDirPath;

    public LocalAssetSyncRunner(AssetProperties assetProperties, LocalAssetSyncHttpClient localAssetSyncHttpClient) {
        this.manifestLocation = assetProperties.manifestLocation();
        this.localAssetSyncHttpClient = localAssetSyncHttpClient;
        this.localDirPath = AssetPathUtil.buildLocalDirPath(assetProperties.localDir());
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() throws Exception {
        log.info("Local development detected. Syncing local assets.");
        syncAssets();
    }

    private void syncAssets() throws IOException, InterruptedException {
        final Set<String> assetManifestPaths = readAssetManifestPaths();
        Files.createDirectories(localDirPath);
        cleanupStaleTempFiles();

        var downloadedCount = 0;
        var skippedCount = 0;
        final List<String> notFoundAssets = new ArrayList<>();

        for (final var relativePath : assetManifestPaths) {
            final var outcome = performSync(relativePath);
            switch (outcome) {
                case DOWNLOADED -> downloadedCount++;
                case SKIPPED -> skippedCount++;
                case NOT_FOUND -> notFoundAssets.add(relativePath);
            }
        }

        log.info(
                "Completed syncing local assets: {} downloaded, {} skipped, {} not found",
                downloadedCount,
                skippedCount,
                notFoundAssets.size());

        if (!notFoundAssets.isEmpty()) {
            log.warn("Assets in manifest not found remotely ({}): {}", notFoundAssets.size(), notFoundAssets);
        }
    }

    private Set<String> readAssetManifestPaths() throws IOException {
        final var paths = new LinkedHashSet<String>();
        final var manifestResource = new ClassPathResource(manifestLocation);

        try (var reader = new BufferedReader(
                new InputStreamReader(manifestResource.getInputStream(), StandardCharsets.UTF_8))) {
            reader.lines()
                    .filter(line -> !line.isBlank())
                    .forEach(paths::add);
        }

        if (paths.isEmpty()) {
            throw new IllegalStateException("The asset manifest is empty. TODO add some actionable thing to do");
        }

        log.info("Found {} assets from the asset manifest", paths.size());
        return paths;
    }

    private SyncOutcome performSync(String relativePathAsString) throws IOException, InterruptedException {
        final var targetFile = localDirPath.resolve(relativePathAsString);

        if (Files.exists(targetFile)) {
            if (Files.size(targetFile) > 0) { // quick sanity check for 0 byte files
                log.debug("Asset already exists locally (skipping download): {}", targetFile);
                return SyncOutcome.SKIPPED;
            }
            log.warn("Removing empty existing asset file before re-downloading: {}", targetFile);
            Files.deleteIfExists(targetFile);
        }

        final var parentDir = createParentDirectories(targetFile);
        final var tempFile = parentDir.resolve(".download-" + UUID.randomUUID() + ".part");
        try {
            final var assetExists = localAssetSyncHttpClient.downloadAsset(relativePathAsString, tempFile);
            if (!assetExists) {
                log.warn("Asset not found remotely (skipping download): {}", relativePathAsString);
                return SyncOutcome.NOT_FOUND;
            }
            moveTempFileIntoPlace(tempFile, targetFile);
            log.info("Downloaded local asset: {}", targetFile);
            return SyncOutcome.DOWNLOADED;
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private Path createParentDirectories(Path targetFile) throws IOException {
        final var parentDir = targetFile.getParent();
        if (parentDir != null) {
            Files.createDirectories(parentDir);
        }
        return parentDir;
    }

    private void moveTempFileIntoPlace(Path tempFile, Path targetFile) throws IOException {
        try {
            Files.move(tempFile, targetFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(tempFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void cleanupStaleTempFiles() throws IOException {
        var deletedCount = 0;
        try (var walk = Files.walk(localDirPath)) {
            final var staleFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        final var name = path.getFileName().toString();
                        return name.startsWith(".download-") && name.endsWith(".part");
                    })
                    .toList();

            for (final var staleFile : staleFiles) {
                if (Files.deleteIfExists(staleFile)) {
                    deletedCount++;
                }
            }
        }

        if (deletedCount > 0) {
            log.info("Cleaned up {} stale temporary asset file(s) from {}", deletedCount, localDirPath);
        }
    }

    private enum SyncOutcome {
        DOWNLOADED,
        SKIPPED,
        NOT_FOUND
    }
}

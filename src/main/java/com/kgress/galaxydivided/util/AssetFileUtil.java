package com.kgress.galaxydivided.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.nio.file.Path;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AssetFileUtil {

    public static final String TEMP_PREFIX = ".download-";
    public static final String TEMP_SUFFIX = ".part";

    private static String ensureTrailingSlash(Path filePath) {
        var pathAsString = filePath.toUri().toString();
        if (!pathAsString.endsWith("/")) {
            pathAsString = pathAsString + "/";
        }
        return pathAsString;
    }

    public static Path buildLocalDirPath(String localDir) {
        return Path.of(localDir.strip()).toAbsolutePath();
    }

    public static String resolveLocalDirUri(String localDir) {
        final var localPath = buildLocalDirPath(localDir);
        return ensureTrailingSlash(localPath);
    }

    public static boolean isTempFile(Path path) {
        final var name = path.getFileName().toString();
        return name.startsWith(TEMP_PREFIX) && name.endsWith(TEMP_SUFFIX);
    }
}

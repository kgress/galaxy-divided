package com.kgress.galaxydivided;

import java.nio.file.Path;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AssetPathUtil {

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
}

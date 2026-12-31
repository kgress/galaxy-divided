package com.kgress.galaxydivided.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssetFileUtilTest {

    private static final String LOCAL_ASSETS_ROOT_DIR = ".local-assets";

    @Test
    void buildLocalDirPath_returnsAbsolutePath() {
        final Path actual = AssetFileUtil.buildLocalDirPath(LOCAL_ASSETS_ROOT_DIR);

        assertThat(actual).isEqualTo(Path.of(LOCAL_ASSETS_ROOT_DIR).toAbsolutePath());
    }

    @Test
    void buildLocalDirPath_stripsWhitespaceBeforeResolving() {
        final Path actual = AssetFileUtil.buildLocalDirPath("  " + LOCAL_ASSETS_ROOT_DIR + "  ");

        assertThat(actual).isEqualTo(Path.of(LOCAL_ASSETS_ROOT_DIR).toAbsolutePath());
    }

    @Test
    void buildLocalDirPath_throwsNullPointerExceptionWhenInputIsNull() {
        assertThatThrownBy(() -> AssetFileUtil.buildLocalDirPath(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void resolveLocalDirUri_returnsUriEndingWithSlash() {
        final String actual = AssetFileUtil.resolveLocalDirUri(LOCAL_ASSETS_ROOT_DIR);
        final String expectedUri = Path.of(LOCAL_ASSETS_ROOT_DIR).toAbsolutePath().toUri().toString();
        final String expected = expectedUri.endsWith("/") ? expectedUri : expectedUri + "/";

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void resolveLocalDirUri_appendsSlashWhenUriDoesNotEndWithSlash(@TempDir Path tempDir) {
        final Path nonExistentFile = tempDir.resolve("not-a-dir");

        final String actual = AssetFileUtil.resolveLocalDirUri(nonExistentFile.toString());

        assertThat(actual).isEqualTo(nonExistentFile.toUri() + "/");
    }

    @Test
    void resolveLocalDirUri_preservesSingleTrailingSlashWhenUriAlreadyEndsWithSlash(@TempDir Path tempDir)
            throws IOException {
        final Path existingDir = tempDir.resolve(LOCAL_ASSETS_ROOT_DIR);
        Files.createDirectories(existingDir);

        final String actual = AssetFileUtil.resolveLocalDirUri(existingDir.toString());

        assertThat(actual)
                .isEqualTo(existingDir.toUri().toString())
                .endsWith("/")
                .doesNotEndWith("//");
    }

    @Test
    void resolveLocalDirUri_throwsNullPointerExceptionWhenInputIsNull() {
        assertThatThrownBy(() -> AssetFileUtil.resolveLocalDirUri(null))
                .isInstanceOf(NullPointerException.class);
    }
}

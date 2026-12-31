package com.kgress.galaxydivided.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AssetManifestVersionRepository {

    private static final String SELECT_MANIFEST_VERSION_SQL = """
            SELECT version FROM asset_manifest_version WHERE manifest_key = ?
            """;

    private static final String UPSERT_MANIFEST_VERSION_SQL = """
            INSERT INTO asset_manifest_version (manifest_key, version, updated_at)
            VALUES (?, ?, NOW())
            ON CONFLICT (manifest_key) DO UPDATE SET
                version = EXCLUDED.version,
                updated_at = NOW()
            """;

    private final JdbcTemplate jdbcTemplate;

    public AssetManifestVersionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long findVersion(String manifestKey) {
        Long version = jdbcTemplate.query(
                SELECT_MANIFEST_VERSION_SQL,
                rs -> rs.next() ? rs.getLong("version") : 0L,
                manifestKey
        );
        return version == null ? 0L : version;
    }

    public void upsertVersion(String manifestKey, long version) {
        jdbcTemplate.update(UPSERT_MANIFEST_VERSION_SQL, manifestKey, version);
    }
}

package com.kgress.galaxydivided.runners;

import com.kgress.galaxydivided.services.AssetManifestSyncService;
import com.kgress.galaxydivided.services.S3CardDataSyncService;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Syncs the card set JSON data from s3 into the DB, and if executing the app on an environment where
 * sync-enabled = true, download all assets from CloudFront and store them locally.
 */
@Component
public class AssetSyncStartupRunner implements ApplicationRunner {

    private final S3CardDataSyncService s3CardDataSyncService;
    private final ObjectProvider<AssetManifestSyncService> assetManifestSyncService; // lazy load bean

    public AssetSyncStartupRunner(
            S3CardDataSyncService s3CardDataSyncService,
            ObjectProvider<AssetManifestSyncService> assetManifestSyncService
    ) {
        this.s3CardDataSyncService = s3CardDataSyncService;
        this.assetManifestSyncService = assetManifestSyncService;
    }

    @Override
    public void run(@NonNull ApplicationArguments args) {
        s3CardDataSyncService.sync(); // always run for syncing db
        assetManifestSyncService.ifAvailable(AssetManifestSyncService::sync); // only run @ConditionalOnLocalAssetSync
    }
}

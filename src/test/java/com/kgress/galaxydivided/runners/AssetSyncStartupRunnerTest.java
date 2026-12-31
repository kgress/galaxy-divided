package com.kgress.galaxydivided.runners;

import com.kgress.galaxydivided.services.AssetManifestSyncService;
import com.kgress.galaxydivided.services.S3CardDataSyncService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AssetSyncStartupRunnerTest {

    @Mock
    private S3CardDataSyncService s3CardDataSyncService;

    @Mock
    private ObjectProvider<AssetManifestSyncService> assetManifestSyncServiceProvider;

    @Mock
    private AssetManifestSyncService assetManifestSyncService;

    @Mock
    private ApplicationArguments args;

    private AssetSyncStartupRunner runner;

    @BeforeEach
    void setUp() {
        runner = new AssetSyncStartupRunner(s3CardDataSyncService, assetManifestSyncServiceProvider);
    }

    @Test
    void run_syncsCardDataThenManifest_whenManifestServiceIsAvailable() {
        doAnswer(invocation -> {
            Consumer<AssetManifestSyncService> callback = invocation.getArgument(0);
            callback.accept(assetManifestSyncService);
            return null;
        }).when(assetManifestSyncServiceProvider).ifAvailable(any());

        runner.run(args);

        InOrder inOrder = inOrder(s3CardDataSyncService, assetManifestSyncService);
        inOrder.verify(s3CardDataSyncService).sync();
        inOrder.verify(assetManifestSyncService).sync();
        verify(assetManifestSyncServiceProvider).ifAvailable(any());
    }

    @Test
    void run_syncsOnlyCardData_whenManifestServiceIsAbsent() {
        runner.run(args);

        verify(s3CardDataSyncService).sync();
        verify(assetManifestSyncServiceProvider).ifAvailable(any());
        verifyNoInteractions(assetManifestSyncService);
    }

    @Test
    void run_propagatesExceptionAndSkipsManifestSync_whenCardDataSyncFails() {
        IllegalStateException failure = new IllegalStateException("S3 sync failed");
        doThrow(failure).when(s3CardDataSyncService).sync();

        assertThatThrownBy(() -> runner.run(args))
                .isSameAs(failure);

        verify(s3CardDataSyncService).sync();
        verifyNoInteractions(assetManifestSyncServiceProvider, assetManifestSyncService);
    }
}

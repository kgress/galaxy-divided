package com.kgress.galaxydivided.models.data;

public record CardSetSyncResult(
        String cardSet,
        boolean updated,
        int previousVersion,
        int newVersion,
        int upsertedCount
) {
}

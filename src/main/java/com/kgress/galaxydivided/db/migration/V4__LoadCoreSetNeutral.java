package com.kgress.galaxydivided.db.migration;

import org.springframework.core.io.ClassPathResource;

@SuppressWarnings("unused")
public class V4__LoadCoreSetNeutral extends AbstractCardDataMigration {
    public V4__LoadCoreSetNeutral() {
        super(new ClassPathResource("db/data/core-set-neutral.json"));
    }
}

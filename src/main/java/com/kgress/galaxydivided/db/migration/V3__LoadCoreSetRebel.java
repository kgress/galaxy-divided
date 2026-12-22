package com.kgress.galaxydivided.db.migration;

import org.springframework.core.io.ClassPathResource;

@SuppressWarnings("unused")
public class V3__LoadCoreSetRebel extends AbstractCardDataMigration {
    public V3__LoadCoreSetRebel() {
        super(new ClassPathResource("db/data/core-set-rebel.json"));
    }
}

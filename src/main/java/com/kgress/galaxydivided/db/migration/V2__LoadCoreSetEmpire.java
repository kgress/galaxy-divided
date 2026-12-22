package com.kgress.galaxydivided.db.migration;

import org.springframework.core.io.ClassPathResource;

@SuppressWarnings("unused")
public class V2__LoadCoreSetEmpire extends AbstractCardDataMigration {
    public V2__LoadCoreSetEmpire() {
        super(new ClassPathResource("db/data/core-set-empire.json"));
    }
}

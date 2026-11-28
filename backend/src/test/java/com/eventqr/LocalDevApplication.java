package com.eventqr;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.util.UUID;
import org.springframework.boot.SpringApplication;

/** Runs the API on this computer with a temporary database and sample data. Nothing is kept after it stops. */
public class LocalDevApplication {
    public static void main(String[] args) throws Exception {
        EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
        // System properties outrank backend/.env, so this never connects to Supabase.
        System.setProperty("spring.datasource.url", postgres.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "");
        System.setProperty("eventqr.jwt.secret", UUID.randomUUID().toString() + UUID.randomUUID());
        System.setProperty("eventqr.seed.enabled", "true");
        System.setProperty("EVENTQR_API_DOCS", "true");
        // Local-only sample password; see backend/README.md
        System.setProperty("eventqr.seed.password", "EventQr-local-1");
        // Local-only marshal event code for the sample events.
        System.setProperty("eventqr.seed.event-code", "Resume2026");
        SpringApplication.run(EventQrApplication.class, args);
    }
}

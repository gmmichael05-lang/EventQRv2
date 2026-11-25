package com.eventqr.core.seed;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty("eventqr.seed.enabled")
class SeedRunner implements ApplicationRunner {
    private final SampleData sample;
    private final String password;

    SeedRunner(SampleData sample, @Value("${eventqr.seed.password:}") String password) {
        this.sample = sample;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        sample.create(password);
    }
}

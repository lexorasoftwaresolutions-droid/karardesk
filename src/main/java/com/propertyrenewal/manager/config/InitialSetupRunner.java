package com.propertyrenewal.manager.config;

import com.propertyrenewal.manager.service.InitialSetupService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Runs once at start-up so a brand-new deployment has an admin who can log in and create other users. */
@Component
public class InitialSetupRunner implements ApplicationRunner {

    private final InitialSetupService initialSetupService;

    public InitialSetupRunner(InitialSetupService initialSetupService) {
        this.initialSetupService = initialSetupService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        initialSetupService.createInitialAdminIfAbsent();
    }
}

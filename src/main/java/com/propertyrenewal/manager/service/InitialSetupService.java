package com.propertyrenewal.manager.service;

public interface InitialSetupService {

    /** On a brand-new database, creates the first organization and admin user. Returns true if it did. */
    boolean createInitialAdminIfAbsent();
}

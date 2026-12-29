package com.propertyrenewal.manager.repository;

/** Projection: number of users of one organization. */
public interface OrganizationUserCount {

    Long getOrganizationId();

    Long getTotal();
}

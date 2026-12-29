package com.propertyrenewal.manager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/** Audited row that belongs to exactly one organization; every query filters on organizationId. */
@MappedSuperclass
public abstract class TenantAuditedEntity extends AuditedEntity {

    @Column(name = "organization_id", nullable = false, updatable = false)
    private Long organizationId;

    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
}

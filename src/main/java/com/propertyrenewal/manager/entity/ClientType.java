package com.propertyrenewal.manager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Lookup table so a client type name (e.g. "Individual", "Company") is stored once per organization. */
@Entity
@Table(name = "client_types")
public class ClientType extends TenantAuditedEntity {

    @Column(nullable = false, length = 80)
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

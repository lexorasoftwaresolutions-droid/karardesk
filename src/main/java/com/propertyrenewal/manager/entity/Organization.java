package com.propertyrenewal.manager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "organizations")
public class Organization extends AuditedEntity {

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

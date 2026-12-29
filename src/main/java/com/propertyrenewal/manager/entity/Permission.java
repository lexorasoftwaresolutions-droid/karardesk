package com.propertyrenewal.manager.entity;

import com.propertyrenewal.manager.enums.ModulePermission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissions")
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 30)
    private ModulePermission code;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ModulePermission getCode() { return code; }
    public void setCode(ModulePermission code) { this.code = code; }
}

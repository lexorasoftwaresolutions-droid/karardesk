package com.propertyrenewal.manager.enums;

import java.util.Arrays;
import java.util.List;

/** The documents the office must collect. Each client / property can hold one PDF of each type that applies to it. */
public enum DocumentType {
    OWNER_AADHAAR(DocumentOwner.CLIENT, "Owner Aadhaar"),
    OWNER_PAN(DocumentOwner.CLIENT, "Owner PAN"),
    INDEX_II(DocumentOwner.PROPERTY, "Index II");

    private final DocumentOwner owner;
    private final String label;

    DocumentType(DocumentOwner owner, String label) {
        this.owner = owner;
        this.label = label;
    }

    public DocumentOwner getOwner() {
        return owner;
    }

    public String getLabel() {
        return label;
    }

    public static List<DocumentType> requiredFor(DocumentOwner owner) {
        return Arrays.stream(values()).filter(type -> type.owner == owner).toList();
    }
}

package com.propertyrenewal.manager;

import com.propertyrenewal.manager.config.ApplicationProperties;
import com.propertyrenewal.manager.entity.Agreement;
import com.propertyrenewal.manager.entity.AppUser;
import com.propertyrenewal.manager.entity.Client;
import com.propertyrenewal.manager.entity.Document;
import com.propertyrenewal.manager.enums.DocumentType;
import com.propertyrenewal.manager.entity.ClientAddress;
import com.propertyrenewal.manager.entity.ClientType;
import com.propertyrenewal.manager.entity.Permission;
import com.propertyrenewal.manager.entity.Property;
import com.propertyrenewal.manager.entity.Role;
import com.propertyrenewal.manager.enums.AgreementType;
import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.PropertyType;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.security.AuthenticatedUser;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Builders for the objects most tests need. */
public final class TestData {

    public static final Long ORGANIZATION_ID = 7L;
    public static final Instant AUDIT_TIME = Instant.parse("2026-01-15T10:00:00Z");

    private TestData() {
    }

    public static AuthenticatedUser adminUser() {
        return new AuthenticatedUser(1L, ORGANIZATION_ID, "admin", "hash", "Admin User", RoleType.ADMIN, true,
                EnumSet.allOf(ModulePermission.class));
    }

    public static AuthenticatedUser superAdminUser() {
        return new AuthenticatedUser(9L, ORGANIZATION_ID, "root", "hash", "Super Admin", RoleType.SUPER_ADMIN, true,
                EnumSet.allOf(ModulePermission.class));
    }

    public static AuthenticatedUser managerUser(ModulePermission... permissions) {
        Set<ModulePermission> granted = EnumSet.noneOf(ModulePermission.class);
        granted.addAll(List.of(permissions));
        return new AuthenticatedUser(2L, ORGANIZATION_ID, "manager", "hash", "Manager User", RoleType.MANAGER, true, granted);
    }

    public static ApplicationProperties applicationProperties() {
        return new ApplicationProperties(
                new ApplicationProperties.Jwt("0123456789-0123456789-0123456789-ab", 60),
                new ApplicationProperties.Cors(List.of("http://localhost:5173")),
                new ApplicationProperties.Reminders("Asia/Kolkata", 60),
                new ApplicationProperties.Bootstrap("Test Organization", "admin", "Secret@123", "System Admin", "admin@example.com"));
    }

    public static void stampAudit(com.propertyrenewal.manager.entity.AuditedEntity entity, Long id) {
        entity.setId(id);
        entity.setCreatedBy("creator");
        entity.setCreatedAt(AUDIT_TIME);
        entity.setModifiedBy("editor");
        entity.setModifiedAt(AUDIT_TIME);
    }

    public static Client client(Long id) {
        Client client = new Client();
        stampAudit(client, id);
        client.setOrganizationId(ORGANIZATION_ID);
        client.setClientCode("CL-0001");
        client.setOwnerName("Mr. ABC");
        client.setMobileWhatsapp("9876543210");
        client.setEmailId("abc@example.com");
        client.setAadhaarNumber("123412341234");
        client.setPanNumber("ABCDE1234F");
        client.setRemarks("Good tenant history");

        ClientAddress address = new ClientAddress();
        address.setAddressLine1("12 Main Road");
        address.setAddressLine2("Near Temple");
        address.setCity("Pune");
        address.setState("Maharashtra");
        address.setPinCode("411001");
        client.setAddress(address);

        ClientType clientType = new ClientType();
        clientType.setName("Individual");
        client.setClientType(clientType);
        return client;
    }

    public static Document clientDocument(Long id, Client client, DocumentType type) {
        Document document = baseDocument(id, type);
        document.setClient(client);
        return document;
    }

    public static Document propertyDocument(Long id, Property property, DocumentType type) {
        Document document = baseDocument(id, type);
        document.setProperty(property);
        return document;
    }

    private static Document baseDocument(Long id, DocumentType type) {
        Document document = new Document();
        stampAudit(document, id);
        document.setOrganizationId(ORGANIZATION_ID);
        document.setDocumentType(type);
        document.setFileName(type.name().toLowerCase() + ".pdf");
        document.setContentType("application/pdf");
        document.setSizeBytes(1234);
        return document;
    }

    public static Property property(Long id, Client client) {
        Property property = new Property();
        stampAudit(property, id);
        property.setOrganizationId(ORGANIZATION_ID);
        property.setClient(client);
        property.setPropertyType(PropertyType.FLAT);
        property.setJurisdictionType(JurisdictionType.CORPORATION);
        property.setTaluka("Haveli");
        property.setAreaSqFt(new BigDecimal("850.50"));
        property.setBuildingName("Sunrise Heights");
        property.setUnitNumber("B-12");
        property.setFloorNumber("3");
        property.setRoadName("MG Road");
        property.setLocation("Camp");
        property.setSurveyNumber("S-44");
        return property;
    }

    public static Agreement agreement(Long id, Property property, LocalDate startDate, LocalDate endDate) {
        Agreement agreement = new Agreement();
        stampAudit(agreement, id);
        agreement.setOrganizationId(ORGANIZATION_ID);
        agreement.setProperty(property);
        agreement.setAgreementNumber("AG-000" + id);
        agreement.setAgreementType(AgreementType.NEW);
        agreement.setStartDate(startDate);
        agreement.setEndDate(endDate);
        agreement.setMonthlyRent(new BigDecimal("15000.00"));
        agreement.setSecurityDeposit(new BigDecimal("45000.00"));
        agreement.setRemarks("Standard terms");
        return agreement;
    }

    public static AppUser appUser(Long id, RoleType roleType, ModulePermission... permissions) {
        AppUser user = new AppUser();
        stampAudit(user, id);
        user.setOrganizationId(ORGANIZATION_ID);
        user.setUsername("user" + id);
        user.setPasswordHash("hash");
        user.setFullName("User " + id);
        user.setEmailId("user" + id + "@example.com");
        user.setActive(true);
        Role role = new Role();
        role.setName(roleType);
        user.setRole(role);
        Set<Permission> granted = new HashSet<>();
        for (ModulePermission code : permissions) {
            Permission permission = new Permission();
            permission.setCode(code);
            granted.add(permission);
        }
        user.setPermissions(granted);
        return user;
    }
}

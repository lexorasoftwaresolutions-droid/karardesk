package com.propertyrenewal.manager.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "clients")
public class Client extends TenantAuditedEntity {

    @Column(name = "client_code", nullable = false, length = 30)
    private String clientCode;

    @Column(name = "owner_name", nullable = false, length = 150)
    private String ownerName;

    @Column(name = "mobile_whatsapp", nullable = false, length = 15)
    private String mobileWhatsapp;

    @Column(name = "email_id", nullable = false, length = 150)
    private String emailId;

    @Column(name = "aadhaar_number", nullable = false, length = 12)
    private String aadhaarNumber;

    @Column(name = "pan_number", nullable = false, length = 10)
    private String panNumber;

    @Column(length = 500)
    private String remarks;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_type_id")
    private ClientType clientType;

    @OneToOne(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ClientAddress address;

    public String getClientCode() { return clientCode; }
    public void setClientCode(String clientCode) { this.clientCode = clientCode; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getMobileWhatsapp() { return mobileWhatsapp; }
    public void setMobileWhatsapp(String mobileWhatsapp) { this.mobileWhatsapp = mobileWhatsapp; }
    public String getEmailId() { return emailId; }
    public void setEmailId(String emailId) { this.emailId = emailId; }
    public String getAadhaarNumber() { return aadhaarNumber; }
    public void setAadhaarNumber(String aadhaarNumber) { this.aadhaarNumber = aadhaarNumber; }
    public String getPanNumber() { return panNumber; }
    public void setPanNumber(String panNumber) { this.panNumber = panNumber; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public ClientType getClientType() { return clientType; }
    public void setClientType(ClientType clientType) { this.clientType = clientType; }
    public ClientAddress getAddress() { return address; }

    /** Keeps both sides of the one-to-one relationship in sync. */
    public void setAddress(ClientAddress address) {
        this.address = address;
        if (address != null) {
            address.setClient(this);
        }
    }
}

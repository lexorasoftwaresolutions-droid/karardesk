package com.propertyrenewal.manager.entity;

import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.PropertyType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "properties")
public class Property extends TenantAuditedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Enumerated(EnumType.STRING)
    @Column(name = "property_type", nullable = false, length = 20)
    private PropertyType propertyType;

    @Enumerated(EnumType.STRING)
    @Column(name = "jurisdiction_type", nullable = false, length = 20)
    private JurisdictionType jurisdictionType;

    @Column(nullable = false, length = 100)
    private String taluka;

    @Column(name = "area_sq_ft", precision = 10, scale = 2)
    private BigDecimal areaSqFt;

    @Column(name = "building_name", length = 150)
    private String buildingName;

    @Column(name = "unit_number", length = 50)
    private String unitNumber;

    @Column(name = "floor_number", length = 50)
    private String floorNumber;

    @Column(name = "road_name", length = 150)
    private String roadName;

    @Column(length = 150)
    private String location;

    @Column(name = "survey_number", length = 80)
    private String surveyNumber;

    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }
    public PropertyType getPropertyType() { return propertyType; }
    public void setPropertyType(PropertyType propertyType) { this.propertyType = propertyType; }
    public JurisdictionType getJurisdictionType() { return jurisdictionType; }
    public void setJurisdictionType(JurisdictionType jurisdictionType) { this.jurisdictionType = jurisdictionType; }
    public String getTaluka() { return taluka; }
    public void setTaluka(String taluka) { this.taluka = taluka; }
    public BigDecimal getAreaSqFt() { return areaSqFt; }
    public void setAreaSqFt(BigDecimal areaSqFt) { this.areaSqFt = areaSqFt; }
    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
    public String getUnitNumber() { return unitNumber; }
    public void setUnitNumber(String unitNumber) { this.unitNumber = unitNumber; }
    public String getFloorNumber() { return floorNumber; }
    public void setFloorNumber(String floorNumber) { this.floorNumber = floorNumber; }
    public String getRoadName() { return roadName; }
    public void setRoadName(String roadName) { this.roadName = roadName; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getSurveyNumber() { return surveyNumber; }
    public void setSurveyNumber(String surveyNumber) { this.surveyNumber = surveyNumber; }
}

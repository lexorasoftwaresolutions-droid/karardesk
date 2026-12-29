package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.response.PropertyResponse;
import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.PropertyType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.service.PropertyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PropertyControllerTest {

    @Mock
    private PropertyService propertyService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new PropertyController(propertyService));
    }

    private PropertyResponse propertyResponse() {
        return new PropertyResponse(5L, 1L, "CL-0001", "Mr. ABC", PropertyType.FLAT, JurisdictionType.CORPORATION, "Haveli",
                new BigDecimal("850.50"), "Sunrise Heights", "B-12", "3", "MG Road", "Camp", "S-44",
                "creator", Instant.parse("2026-01-01T00:00:00Z"), "editor", Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void searchCanFilterByClientAndText() throws Exception {
        when(propertyService.searchProperties(1L, "sun", null)).thenReturn(List.of(propertyResponse()));

        mockMvc.perform(get("/properties").param("clientId", "1").param("q", "sun"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].clientId").value(1))
                .andExpect(jsonPath("$.data[0].ownerName").value("Mr. ABC"))
                .andExpect(jsonPath("$.data[0].propertyType").value("FLAT"));
    }

    @Test
    void searchWithoutClientSearchesEverything() throws Exception {
        when(propertyService.searchProperties(null, "", null)).thenReturn(List.of());

        mockMvc.perform(get("/properties")).andExpect(status().isOk());
    }

    @Test
    void getPropertyReturnsDetails() throws Exception {
        when(propertyService.getProperty(5L, null)).thenReturn(propertyResponse());

        mockMvc.perform(get("/properties/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.buildingName").value("Sunrise Heights"))
                .andExpect(jsonPath("$.data.createdBy").value("creator"));
    }

    @Test
    void createReturns201() throws Exception {
        when(propertyService.createProperty(any(PropertyRequest.class))).thenReturn(propertyResponse());

        mockMvc.perform(post("/properties").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId":1,"taluka":"Haveli","jurisdictionType":"CORPORATION","propertyType":"FLAT","areaSqFt":850.5}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.message").value("Property saved successfully"));
    }

    @Test
    void createWithoutTalukaReturns400() throws Exception {
        mockMvc.perform(post("/properties").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId":1,"taluka":"","jurisdictionType":"CORPORATION","propertyType":"FLAT"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Taluka is required"));
    }

    @Test
    void unknownPropertyTypeReturns400() throws Exception {
        mockMvc.perform(post("/properties").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId":1,"taluka":"Haveli","jurisdictionType":"CORPORATION","propertyType":"CASTLE"}
                        """))
                .andExpect(status().isBadRequest());
    }


    @Test
    void updateReturns200WithTheUpdatedProperty() throws Exception {
        when(propertyService.updateProperty(eq(5L), any(PropertyRequest.class))).thenReturn(propertyResponse());

        mockMvc.perform(put("/properties/5").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId":1,"taluka":"Haveli","jurisdictionType":"CORPORATION","propertyType":"FLAT"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.message").value("Property updated successfully"));
    }

    @Test
    void updateWithoutTalukaReturns400() throws Exception {
        mockMvc.perform(put("/properties/5").contentType(MediaType.APPLICATION_JSON).content("""
                        {"clientId":1,"taluka":"","jurisdictionType":"CORPORATION","propertyType":"FLAT"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Taluka is required"));
    }

    @Test
    void deleteReturns200WithConfirmationMessage() throws Exception {
        mockMvc.perform(delete("/properties/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Property deleted successfully"));
        verify(propertyService).deleteProperty(5L);
    }

    @Test
    void deleteRefusedByBusinessRuleReturnsTheReason() throws Exception {
        doThrow(new BusinessRuleException("This property has agreements. Agreement history is kept, so it cannot be deleted."))
                .when(propertyService).deleteProperty(5L);

        mockMvc.perform(delete("/properties/5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("has agreements")));
    }
}

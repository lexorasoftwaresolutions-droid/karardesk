package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.dto.response.ExpiredAgreementResponse;
import com.propertyrenewal.manager.enums.AgreementStatus;
import com.propertyrenewal.manager.enums.AgreementType;
import com.propertyrenewal.manager.enums.PropertyType;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.service.AgreementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AgreementControllerTest {

    private static final String RENEWAL_JSON = """
            {"clientId":1,"propertyId":5,"agreementType":"RENEWAL","renewedFromAgreementId":9,
             "startDate":"2026-10-01","endDate":"2027-08-31","monthlyRent":16500,"securityDeposit":null,"remarks":""}
            """;

    @Mock
    private AgreementService agreementService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new AgreementController(agreementService));
    }

    private AgreementResponse agreementResponse() {
        return new AgreementResponse(9L, "AG-0009", AgreementType.NEW, 1L, 5L, null, LocalDate.of(2025, 11, 1),
                LocalDate.of(2026, 9, 30), new BigDecimal("15000.00"), null, null, AgreementStatus.EXPIRED,
                "creator", Instant.parse("2026-01-01T00:00:00Z"), "editor", Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void historyIsAlwaysAskedForOneClientAndOneProperty() throws Exception {
        when(agreementService.getAgreementHistory(1L, 5L, null)).thenReturn(List.of(agreementResponse()));

        mockMvc.perform(get("/agreements").param("clientId", "1").param("propertyId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].agreementNumber").value("AG-0009"))
                .andExpect(jsonPath("$.data[0].status").value("EXPIRED"))
                .andExpect(jsonPath("$.data[0].startDate[0]").value(2025))
                .andExpect(jsonPath("$.data[0].startDate[1]").value(11))
                .andExpect(jsonPath("$.data[0].startDate[2]").value(1));
    }

    @Test
    void historyWithoutThePropertyIsRejected() throws Exception {
        mockMvc.perform(get("/agreements").param("clientId", "1")).andExpect(status().isBadRequest());
    }

    @Test
    void getAgreementReturnsItsDetails() throws Exception {
        when(agreementService.getAgreement(9L, null)).thenReturn(agreementResponse());

        mockMvc.perform(get("/agreements/9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.propertyId").value(5))
                .andExpect(jsonPath("$.data.monthlyRent").value(15000.00));
    }

    @Test
    void expiredAgreementsIncludeClientAndPropertyDetails() throws Exception {
        when(agreementService.getExpiredAgreements(null)).thenReturn(List.of(new ExpiredAgreementResponse(
                9L, "AG-0009", "Mr. ABC", "9876543210", PropertyType.FLAT, "Sunrise Heights",
                "B-12", "3", "MG Road", "Camp", "Haveli", new BigDecimal("850.50"),
                "S-44", LocalDate.of(2026, 9, 30), 74, "TOK-9"))));

        mockMvc.perform(get("/agreements/expired"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].clientName").value("Mr. ABC"))
                .andExpect(jsonPath("$.data[0].mobileWhatsapp").value("9876543210"))
                .andExpect(jsonPath("$.data[0].buildingName").value("Sunrise Heights"))
                .andExpect(jsonPath("$.data[0].agreementEndDate[0]").value(2026))
                .andExpect(jsonPath("$.data[0].agreementEndDate[1]").value(9))
                .andExpect(jsonPath("$.data[0].agreementEndDate[2]").value(30))
                .andExpect(jsonPath("$.data[0].expiredInDays").value(74))
                .andExpect(jsonPath("$.data[0].tokenNo").value("TOK-9"));
    }

    @Test
    void expiringAgreementsUseTheSameDetailResponse() throws Exception {
        when(agreementService.getExpiringAgreements(null)).thenReturn(List.of(new ExpiredAgreementResponse(
                10L, "AG-0010", "Mr. ABC", "9876543210", PropertyType.FLAT, "Sunrise Heights",
                "B-12", "3", "MG Road", "Camp", "Haveli", new BigDecimal("850.50"),
                "S-44", LocalDate.of(2026, 10, 13), 0, "TOK-10"))));

        mockMvc.perform(get("/agreements/expiring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].clientName").value("Mr. ABC"))
                .andExpect(jsonPath("$.data[0].mobileWhatsapp").value("9876543210"))
                .andExpect(jsonPath("$.data[0].buildingName").value("Sunrise Heights"))
                .andExpect(jsonPath("$.data[0].agreementEndDate[2]").value(13));
    }

    @Test
    void createRenewalReturns201() throws Exception {
        when(agreementService.createAgreement(any(AgreementRequest.class))).thenReturn(agreementResponse());

        mockMvc.perform(post("/agreements").contentType(MediaType.APPLICATION_JSON).content(RENEWAL_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Agreement saved successfully"));
    }

    @Test
    void businessRuleBreakReturns400WithMessage() throws Exception {
        when(agreementService.createAgreement(any(AgreementRequest.class)))
                .thenThrow(new BusinessRuleException("This agreement has already been renewed"));

        mockMvc.perform(post("/agreements").contentType(MediaType.APPLICATION_JSON).content(RENEWAL_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This agreement has already been renewed"));
    }

    @Test
    void createWithoutRentOrDatesReturns400() throws Exception {
        mockMvc.perform(post("/agreements").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clientId\":1,\"propertyId\":5,\"agreementType\":\"NEW\"}"))
                .andExpect(status().isBadRequest());
    }
}

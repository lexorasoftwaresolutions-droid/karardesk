package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.exception.BusinessRuleException;
import com.propertyrenewal.manager.exception.DuplicateResourceException;
import com.propertyrenewal.manager.exception.ResourceNotFoundException;
import com.propertyrenewal.manager.service.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
class ClientControllerTest {

    private static final String VALID_CLIENT_JSON = """
            {"ownerName":"Mr. ABC","mobileWhatsapp":"9876543210","emailId":"abc@example.com",
             "aadhaarNumber":"123412341234","panNumber":"ABCDE1234F","addressLine1":"12 Main Road",
             "city":"Pune","state":"Maharashtra","pinCode":"411001","clientType":"Individual"}
            """;

    @Mock
    private ClientService clientService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = ControllerTestSupport.mockMvcFor(new ClientController(clientService));
    }

    private ClientResponse clientResponse() {
        return new ClientResponse(1L, "CL-0001", "Mr. ABC", "9876543210", "abc@example.com", "123412341234", "ABCDE1234F",
                "12 Main Road", null, "Pune", "Maharashtra", "411001", "Individual", null, 0L,
                "creator", Instant.parse("2026-01-01T00:00:00Z"), "editor", Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void searchPassesTheQueryTextAndReturnsSummaries() throws Exception {
        when(clientService.searchClients("abc", null)).thenReturn(List.of(
                new ClientSummaryResponse(1L, "CL-0001", "Mr. ABC", "9876543210", "abc@example.com", "Pune", "Individual", 4L)));

        mockMvc.perform(get("/clients").param("q", "abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].ownerName").value("Mr. ABC"))
                .andExpect(jsonPath("$.data[0].propertyCount").value(4));
    }

    @Test
    void searchWithoutQueryListsEveryone() throws Exception {
        when(clientService.searchClients("", null)).thenReturn(List.of());

        mockMvc.perform(get("/clients")).andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void getClientReturnsFullDetailsIncludingAuditFields() throws Exception {
        when(clientService.getClient(1L, 42L)).thenReturn(clientResponse());

        mockMvc.perform(get("/clients/1").param("organizationId", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clientCode").value("CL-0001"))
                .andExpect(jsonPath("$.data.createdBy").value("creator"))
                .andExpect(jsonPath("$.data.modifiedBy").value("editor"));
    }

    @Test
    void unknownClientReturns404WithMessage() throws Exception {
        when(clientService.getClient(99L, null)).thenThrow(new ResourceNotFoundException("Client not found"));

        mockMvc.perform(get("/clients/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Client not found"));
    }

    @Test
    void createReturns201WithTheNewClientId() throws Exception {
        when(clientService.createClient(any(ClientRequest.class))).thenReturn(clientResponse());

        mockMvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON).content(VALID_CLIENT_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.message").value("Client saved successfully"));
    }

    @Test
    void createWithBadMobileAndPanReturns400ListingBothProblems() throws Exception {
        String badJson = VALID_CLIENT_JSON.replace("9876543210", "123").replace("ABCDE1234F", "bad");

        mockMvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON).content(badJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("valid 10-digit mobile")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("PAN format")));
    }

    @Test
    void duplicatePanReturns409() throws Exception {
        when(clientService.createClient(any(ClientRequest.class)))
                .thenThrow(new DuplicateResourceException("A client with this PAN number already exists"));

        mockMvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON).content(VALID_CLIENT_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A client with this PAN number already exists"));
    }


    @Test
    void updateReturns200WithTheUpdatedClient() throws Exception {
        when(clientService.updateClient(eq(1L), any(ClientRequest.class))).thenReturn(clientResponse());

        mockMvc.perform(put("/clients/1").contentType(MediaType.APPLICATION_JSON).content(VALID_CLIENT_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.message").value("Client updated successfully"));
    }

    @Test
    void updateWithInvalidDataReturns400() throws Exception {
        String badJson = VALID_CLIENT_JSON.replace("ABCDE1234F", "bad");

        mockMvc.perform(put("/clients/1").contentType(MediaType.APPLICATION_JSON).content(badJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("PAN format")));
    }

    @Test
    void updateOfUnknownClientReturns404() throws Exception {
        when(clientService.updateClient(eq(99L), any(ClientRequest.class)))
                .thenThrow(new ResourceNotFoundException("Client not found"));

        mockMvc.perform(put("/clients/99").contentType(MediaType.APPLICATION_JSON).content(VALID_CLIENT_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns200WithConfirmationMessage() throws Exception {
        mockMvc.perform(delete("/clients/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Client deleted successfully"));
        verify(clientService).deleteClient(1L);
    }

    @Test
    void deleteRefusedByBusinessRuleReturns400WithTheReason() throws Exception {
        doThrow(new BusinessRuleException("This client still has 2 properties. Delete the properties first."))
                .when(clientService).deleteClient(1L);

        mockMvc.perform(delete("/clients/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Delete the properties first")));
    }
}

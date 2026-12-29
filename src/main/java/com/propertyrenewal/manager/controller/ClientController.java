package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.security.AccessRules;
import com.propertyrenewal.manager.service.ClientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    @PreAuthorize(AccessRules.READ_CLIENTS)
    public ApiResponse<List<ClientSummaryResponse>> searchClients(@RequestParam(name = "q", defaultValue = "") String searchText,
                                                                   @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(clientService.searchClients(searchText, organizationId));
    }

    @GetMapping("/{clientId}")
    @PreAuthorize(AccessRules.READ_CLIENTS)
    public ApiResponse<ClientResponse> getClient(@PathVariable Long clientId,
                                                 @RequestParam(name = "organizationId", required = false) Long organizationId) {
        return ApiResponse.of(clientService.getClient(clientId, organizationId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AccessRules.MODIFY_CLIENTS)
    public ApiResponse<ClientResponse> createClient(@Valid @RequestBody ClientRequest request) {
        return ApiResponse.of(clientService.createClient(request), "Client saved successfully");
    }

    @PutMapping("/{clientId}")
    @PreAuthorize(AccessRules.MODIFY_CLIENTS)
    public ApiResponse<ClientResponse> updateClient(@PathVariable Long clientId, @Valid @RequestBody ClientRequest request) {
        return ApiResponse.of(clientService.updateClient(clientId, request), "Client updated successfully");
    }

    @DeleteMapping("/{clientId}")
    @PreAuthorize(AccessRules.MODIFY_CLIENTS)
    public ApiResponse<Void> deleteClient(@PathVariable Long clientId) {
        clientService.deleteClient(clientId);
        return ApiResponse.of(null, "Client deleted successfully");
    }
}

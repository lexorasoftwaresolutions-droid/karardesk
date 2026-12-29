package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;

import java.util.List;

public interface ClientService {

    /** Searches clients by name, client id or mobile; blank text lists all within the resolved read scope. */
    List<ClientSummaryResponse> searchClients(String searchText, Long organizationId);

    ClientResponse getClient(Long clientId, Long organizationId);

    ClientResponse createClient(ClientRequest request);

    /** Changes the editable details of a client. The client code never changes. */
    ClientResponse updateClient(Long clientId, ClientRequest request);

    /** Deletes a client; refused while the client still owns properties. */
    void deleteClient(Long clientId);
}

package com.propertyrenewal.manager.dto;

import com.propertyrenewal.manager.dto.response.AgreementResponse;
import com.propertyrenewal.manager.dto.response.ClientResponse;
import com.propertyrenewal.manager.dto.response.ClientSummaryResponse;
import com.propertyrenewal.manager.enums.AgreementStatus;
import com.propertyrenewal.manager.enums.AgreementType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseCopyHelpersTest {

    @Test
    void clientResponseCopyChangesOnlyThePropertyCount() {
        ClientResponse original = new ClientResponse(1L, "CL-0001", "Mr. ABC", "9876543210", "a@b.com", "123412341234",
                "ABCDE1234F", "Line 1", "Line 2", "Pune", "MH", "411001", "Individual", "note", null,
                "creator", Instant.EPOCH, "editor", Instant.EPOCH);

        ClientResponse copy = ClientResponse.withPropertyCount(original, 4L);

        assertThat(copy.propertyCount()).isEqualTo(4L);
        assertThat(copy).usingRecursiveComparison().ignoringFields("propertyCount").isEqualTo(original);
    }

    @Test
    void clientSummaryCopyChangesOnlyThePropertyCount() {
        ClientSummaryResponse original = new ClientSummaryResponse(1L, "CL-0001", "Mr. ABC", "9876543210", "a@b.com",
                "Pune", "Individual", null);

        ClientSummaryResponse copy = ClientSummaryResponse.withPropertyCount(original, 2L);

        assertThat(copy.propertyCount()).isEqualTo(2L);
        assertThat(copy.ownerName()).isEqualTo("Mr. ABC");
    }

    @Test
    void agreementCopyChangesOnlyTheStatus() {
        AgreementResponse original = new AgreementResponse(1L, "AG-0001", AgreementType.NEW, 2L, 3L, null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 30), new BigDecimal("1000"), null, null, null,
                "creator", Instant.EPOCH, "editor", Instant.EPOCH);

        AgreementResponse copy = AgreementResponse.withStatus(original, AgreementStatus.RENEWAL_DUE);

        assertThat(copy.status()).isEqualTo(AgreementStatus.RENEWAL_DUE);
        assertThat(copy).usingRecursiveComparison().ignoringFields("status").isEqualTo(original);
    }
}

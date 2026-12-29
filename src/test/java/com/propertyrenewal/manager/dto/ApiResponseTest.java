package com.propertyrenewal.manager.dto;

import com.propertyrenewal.manager.dto.response.ApiResponse;
import com.propertyrenewal.manager.dto.response.ErrorResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @Test
    void wrapsDataWithDefaultMessage() {
        ApiResponse<String> response = ApiResponse.of("payload");
        assertThat(response.data()).isEqualTo("payload");
        assertThat(response.message()).isEqualTo("Success");
    }

    @Test
    void wrapsDataWithCustomMessage() {
        assertThat(ApiResponse.of(5, "Saved").message()).isEqualTo("Saved");
    }

    @Test
    void errorResponseCarriesMessageAndTimestamp() {
        ErrorResponse error = ErrorResponse.of("Something failed");
        assertThat(error.message()).isEqualTo("Something failed");
        assertThat(error.timestamp()).isNotNull();
    }
}

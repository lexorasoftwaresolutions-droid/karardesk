package com.propertyrenewal.manager.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientRequest(
        @NotBlank(message = "Client name is required") @Size(max = 150) String ownerName,
        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number") String mobileWhatsapp,
        @NotBlank(message = "Email id is required") @Email(message = "Enter a valid email address") @Size(max = 150) String emailId,
        @NotBlank(message = "Aadhaar number is required")
        @Pattern(regexp = "^\\d{12}$", message = "Aadhaar must be 12 digits") String aadhaarNumber,
        @NotBlank(message = "PAN number is required")
        @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]$", message = "PAN format is ABCDE1234F") String panNumber,
        @NotBlank(message = "Address line 1 is required") @Size(max = 200) String addressLine1,
        @Size(max = 200) String addressLine2,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @NotBlank(message = "Pin code is required")
        @Pattern(regexp = "^\\d{6}$", message = "Pin code must be 6 digits") String pinCode,
        @Size(max = 80) String clientType,
        @Size(max = 500) String remarks) {
}

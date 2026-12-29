package com.karar.desk.dto.response;

import java.util.List;

public record LoginResponse(String token, String username, String fullName, String role, List<String> permissions,
                            Long organizationId, String organizationName) {
}

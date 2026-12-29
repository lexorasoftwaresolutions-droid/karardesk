package com.propertyrenewal.manager.service;

import com.propertyrenewal.manager.dto.request.LoginRequest;
import com.propertyrenewal.manager.dto.response.LoginResponse;

public interface AuthenticationService {

    LoginResponse login(LoginRequest request);
}

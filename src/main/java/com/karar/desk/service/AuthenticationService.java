package com.karar.desk.service;

import com.karar.desk.dto.request.LoginRequest;
import com.karar.desk.dto.response.LoginResponse;

public interface AuthenticationService {

    LoginResponse login(LoginRequest request);
}

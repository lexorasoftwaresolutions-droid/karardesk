package com.propertyrenewal.manager.controller;

import com.propertyrenewal.manager.exception.GlobalExceptionHandler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Builds a MockMvc around one controller, using the real error handler so error bodies match production. */
final class ControllerTestSupport {

    private ControllerTestSupport() {
    }

    static MockMvc mockMvcFor(Object controller) {
        return MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
    }
}

package com.propertyrenewal.manager.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Safety net: every endpoint (except login) must declare who may call it. A new endpoint added without
 * @PreAuthorize would otherwise be open to any logged-in user.
 */
class ControllerAccessAnnotationsTest {

    private static final List<Class<?>> CONTROLLERS = List.of(
            DashboardController.class, ClientController.class, PropertyController.class, AgreementController.class,
            ReminderController.class, ReminderSettingController.class, UserManagementController.class,
            DocumentController.class, OrganizationController.class);

    private boolean isEndpoint(Method method) {
        return method.isAnnotationPresent(GetMapping.class) || method.isAnnotationPresent(PostMapping.class)
                || method.isAnnotationPresent(PutMapping.class) || method.isAnnotationPresent(DeleteMapping.class)
                || method.isAnnotationPresent(PatchMapping.class) || method.isAnnotationPresent(RequestMapping.class);
    }

    @Test
    void everyEndpointDeclaresItsAccessRule() {
        for (Class<?> controller : CONTROLLERS) {
            boolean classLevelRule = controller.isAnnotationPresent(PreAuthorize.class);
            for (Method method : controller.getDeclaredMethods()) {
                if (isEndpoint(method)) {
                    assertThat(classLevelRule || method.isAnnotationPresent(PreAuthorize.class))
                            .as(controller.getSimpleName() + "." + method.getName() + " needs @PreAuthorize")
                            .isTrue();
                }
            }
        }
    }

    @Test
    void changingDataNeedsAModifyRuleAndTheLoginEndpointIsTheOnlyPublicOne() throws Exception {
        assertThat(ClientController.class.getMethod("createClient", com.propertyrenewal.manager.dto.request.ClientRequest.class)
                .getAnnotation(PreAuthorize.class).value()).contains("'ADMIN','MANAGER'");
        assertThat(ReminderSettingController.class.getMethod("updateSettings", com.propertyrenewal.manager.dto.request.ReminderSettingRequest.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo(com.propertyrenewal.manager.security.AccessRules.ADMIN_ONLY);
        assertThat(UserManagementController.class.getAnnotation(PreAuthorize.class).value()).isEqualTo(com.propertyrenewal.manager.security.AccessRules.ADMIN_ONLY);
        assertThat(OrganizationController.class.getMethod("listOrganizations").getAnnotation(PreAuthorize.class).value())
                .as("admins may view organizations to select a user directory").isEqualTo(com.propertyrenewal.manager.security.AccessRules.ADMIN_ONLY);
        assertThat(OrganizationController.class.getMethod("createOrganization",
                com.propertyrenewal.manager.dto.request.OrganizationRequest.class).getAnnotation(PreAuthorize.class).value())
                .as("only super admins may create organizations").isEqualTo(com.propertyrenewal.manager.security.AccessRules.SUPER_ADMIN_ONLY);
        assertThat(AuthenticationController.class.isAnnotationPresent(PreAuthorize.class)).isFalse();
    }
}

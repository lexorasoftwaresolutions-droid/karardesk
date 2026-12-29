package com.propertyrenewal.manager.dto;

import com.propertyrenewal.manager.dto.request.AgreementRequest;
import com.propertyrenewal.manager.dto.request.ClientRequest;
import com.propertyrenewal.manager.dto.request.CreateUserRequest;
import com.propertyrenewal.manager.dto.request.LoginRequest;
import com.propertyrenewal.manager.dto.request.PropertyRequest;
import com.propertyrenewal.manager.dto.request.ReminderSettingRequest;
import com.propertyrenewal.manager.dto.request.UpdateUserRequest;
import com.propertyrenewal.manager.enums.AgreementType;
import com.propertyrenewal.manager.enums.JurisdictionType;
import com.propertyrenewal.manager.enums.ModulePermission;
import com.propertyrenewal.manager.enums.PropertyType;
import com.propertyrenewal.manager.enums.RoleType;
import com.propertyrenewal.manager.enums.SchedulerFrequency;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Server-side twin of the front-end validation rules. */
class RequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private ClientRequest clientWith(String mobile, String aadhaar, String pan, String pinCode, String email) {
        return new ClientRequest("Mr. ABC", mobile, email, aadhaar, pan, "12 Main Road", null, "Pune", "MH", pinCode, "Individual", null);
    }

    @Test
    void validClientPasses() {
        assertThat(validator.validate(clientWith("9876543210", "123412341234", "ABCDE1234F", "411001", "a@b.com"))).isEmpty();
    }

    @Test
    void invalidClientFieldsAreEachReported() {
        assertThat(validator.validate(clientWith("12345", "123412341234", "ABCDE1234F", "411001", "a@b.com"))).hasSize(1);
        assertThat(validator.validate(clientWith("9876543210", "1234", "ABCDE1234F", "411001", "a@b.com"))).hasSize(1);
        assertThat(validator.validate(clientWith("9876543210", "123412341234", "abcde1234f", "411001", "a@b.com"))).hasSize(1);
        assertThat(validator.validate(clientWith("9876543210", "123412341234", "ABCDE1234F", "41100", "a@b.com"))).hasSize(1);
        assertThat(validator.validate(clientWith("9876543210", "123412341234", "ABCDE1234F", "411001", "not-an-email"))).hasSize(1);
    }

    @Test
    void blankClientNameIsRejected() {
        ClientRequest request = new ClientRequest(" ", "9876543210", "a@b.com", "123412341234", "ABCDE1234F",
                "Line", null, null, null, "411001", null, null);
        assertThat(validator.validate(request)).hasSize(1);
    }

    @Test
    void propertyNeedsClientTalukaAndTypes() {
        PropertyRequest valid = new PropertyRequest(1L, "Haveli", JurisdictionType.CORPORATION, PropertyType.FLAT,
                new BigDecimal("500"), null, null, null, null, null, null);
        PropertyRequest invalid = new PropertyRequest(null, " ", null, null, new BigDecimal("-1"), null, null, null, null, null, null);

        assertThat(validator.validate(valid)).isEmpty();
        assertThat(validator.validate(invalid)).hasSize(5);
    }

    @Test
    void agreementNeedsDatesAndPositiveRent() {
        AgreementRequest valid = new AgreementRequest(1L, 2L, AgreementType.NEW, null, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 11, 30), new BigDecimal("15000"), null, null, "TOK-1");
        AgreementRequest invalid = new AgreementRequest(null, null, null, null, null, null,
                new BigDecimal("0"), null, null, null);

        assertThat(validator.validate(valid)).isEmpty();
        assertThat(validator.validate(invalid)).hasSize(7);
    }

    @Test
    void userRequestsEnforcePasswordAndEmailRules() {
        CreateUserRequest valid = new CreateUserRequest("newuser", "New User", "n@b.com", "password1", RoleType.MANAGER,
                Set.of(ModulePermission.CLIENTS), true);
        CreateUserRequest weak = new CreateUserRequest("abc", "New User", "bad", "short", null, null, true);

        assertThat(validator.validate(valid)).isEmpty();
        assertThat(validator.validate(weak)).hasSize(4);
        assertThat(validator.validate(new UpdateUserRequest("Name", "n@b.com", RoleType.VIEWER, Set.of(), true))).isEmpty();
        assertThat(validator.validate(new UpdateUserRequest("", "bad", null, null, true))).hasSize(3);
    }

    @Test
    void loginNeedsUsernameAndPassword() {
        assertThat(validator.validate(new LoginRequest("admin", "secret"))).isEmpty();
        assertThat(validator.validate(new LoginRequest("", ""))).hasSize(2);
    }

    @Test
    void reminderSettingNeedsAFrequency() {
        assertThat(validator.validate(new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.DAILY, null, null))).isEmpty();
        assertThat(validator.validate(new ReminderSettingRequest(true, Set.of(60), null, null, null))).hasSize(1);
    }


    @Test
    void whatsappSettingsAreCheckedForFormat() {
        assertThat(validator.validate(new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.DAILY, null, null,
                true, "91", "renewal_reminder", "en_US"))).isEmpty();
        assertThat(validator.validate(new ReminderSettingRequest(true, Set.of(60), SchedulerFrequency.DAILY, null, null,
                true, "+91", "Renewal Reminder", "english"))).hasSize(3);
    }


    @Test
    void organizationNeedsAReasonableName() {
        assertThat(validator.validate(new com.propertyrenewal.manager.dto.request.OrganizationRequest("Acme Estates"))).isEmpty();
        assertThat(validator.validate(new com.propertyrenewal.manager.dto.request.OrganizationRequest(" "))).isNotEmpty();
        assertThat(validator.validate(new com.propertyrenewal.manager.dto.request.OrganizationRequest("A"))).hasSize(1);
    }
}

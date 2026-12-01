package com.medicalcenter.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Patient registration and update form (Appendix A). */
public record PatientRequest(
        @NotBlank(message = "First name is required") @Size(max = 60) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 60) String lastName,
        @NotNull(message = "Date of birth is required") @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^\\+?[0-9 ]{7,20}$", message = "Phone must contain 7 to 20 digits, optionally starting with +")
        String phone,
        @Email(message = "Email must be a valid address") String email,
        @Size(max = 200) String address,
        @Size(max = 100) String emergencyContact,
        @Size(max = 2000) String medicalInformation) {
}

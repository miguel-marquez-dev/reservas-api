package dev.miguelmarquez.reservas.staff;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class StaffDtos {

    private StaffDtos() {
    }

    public record CreateStaffRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Role role) {
    }

    public record StaffResponse(UUID id, String fullName, String email, Role role) {

        static StaffResponse from(AppUser user) {
            return new StaffResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
        }
    }
}

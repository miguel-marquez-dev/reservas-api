package dev.miguelmarquez.reservas.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public final class ServiceDtos {

    private ServiceDtos() {
    }

    public record ServiceRequest(
            @NotBlank @Size(max = 120) String name,
            @Min(5) @Max(480) int durationMinutes,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price) {
    }

    public record ServiceResponse(UUID id, String name, int durationMinutes, BigDecimal price, boolean active) {

        static ServiceResponse from(ServiceOffering s) {
            return new ServiceResponse(s.getId(), s.getName(), s.getDurationMinutes(), s.getPrice(), s.isActive());
        }
    }
}

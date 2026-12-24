package com.mlisboabreu.parking.dto;

import com.mlisboabreu.parking.entity.ParkingSession;
import com.mlisboabreu.parking.entity.Vehicle;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class Dtos {

    private Dtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record TokenResponse(String accessToken, String tokenType) {
    }

    public record VehicleRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9]{7}$", message = "plate must have 7 letters/digits") String plate,
            @NotBlank @Size(max = 60) String model) {
    }

    public record VehicleResponse(Long id, String plate, String model) {
        public static VehicleResponse from(Vehicle v) {
            return new VehicleResponse(v.getId(), v.getPlate(), v.getModel());
        }
    }

    public record SessionResponse(Long id, Long vehicleId, String plate,
                                  Instant entryTime, Instant exitTime, BigDecimal fee, boolean open) {
        public static SessionResponse from(ParkingSession s) {
            return new SessionResponse(s.getId(), s.getVehicle().getId(), s.getVehicle().getPlate(),
                    s.getEntryTime(), s.getExitTime(), s.getFee(), s.isOpen());
        }
    }

    public record RevenueResponse(Instant from, Instant to, BigDecimal total) {
    }
}

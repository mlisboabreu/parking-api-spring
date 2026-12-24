package com.mlisboabreu.parking.service;

import com.mlisboabreu.parking.dto.Dtos.VehicleRequest;
import com.mlisboabreu.parking.entity.AppUser;
import com.mlisboabreu.parking.entity.ParkingSession;
import com.mlisboabreu.parking.entity.Vehicle;
import com.mlisboabreu.parking.exception.ConflictException;
import com.mlisboabreu.parking.exception.ResourceNotFoundException;
import com.mlisboabreu.parking.repository.ParkingSessionRepository;
import com.mlisboabreu.parking.repository.UserRepository;
import com.mlisboabreu.parking.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParkingServiceTest {

    private static final String EMAIL = "ana@example.com";

    @Mock UserRepository users;
    @Mock VehicleRepository vehicles;
    @Mock ParkingSessionRepository sessions;

    private final Instant entryTime = Instant.parse("2026-01-10T10:00:00Z");
    private ParkingService service;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        // fixed clock: "now" is 2h30 after entry -> 3 started hours -> R$ 24.00
        Clock clock = Clock.fixed(entryTime.plusSeconds(150 * 60), ZoneOffset.UTC);
        service = new ParkingService(users, vehicles, sessions, new FeeCalculator(new BigDecimal("8.00"), 15), clock);
        vehicle = new Vehicle("ABC1D23", "Fiat Uno", new AppUser(EMAIL, "hash"));
    }

    @Test
    void registerVehicleRejectsDuplicatedPlate() {
        when(vehicles.existsByPlate("ABC1D23")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.registerVehicle(EMAIL, new VehicleRequest("abc1d23", "Fiat Uno")));
        verify(vehicles, never()).save(any());
    }

    @Test
    void enterFailsForVehicleOfAnotherUser() {
        when(vehicles.findByIdAndOwnerEmail(1L, EMAIL)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.enter(EMAIL, 1L));
    }

    @Test
    void enterFailsWhenVehicleIsAlreadyParked() {
        when(vehicles.findByIdAndOwnerEmail(1L, EMAIL)).thenReturn(Optional.of(vehicle));
        when(sessions.existsByVehicleIdAndExitTimeIsNull(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.enter(EMAIL, 1L));
    }

    @Test
    void exitClosesSessionAndChargesFee() {
        ParkingSession session = new ParkingSession(vehicle, entryTime);
        when(sessions.findByIdAndOwnerEmail(5L, EMAIL)).thenReturn(Optional.of(session));

        ParkingSession closed = service.exit(EMAIL, 5L);

        assertFalse(closed.isOpen());
        assertEquals(new BigDecimal("24.00"), closed.getFee());
    }

    @Test
    void exitFailsWhenSessionIsAlreadyClosed() {
        ParkingSession session = new ParkingSession(vehicle, entryTime);
        session.close(entryTime.plusSeconds(60), BigDecimal.ZERO);
        when(sessions.findByIdAndOwnerEmail(5L, EMAIL)).thenReturn(Optional.of(session));

        assertThrows(ConflictException.class, () -> service.exit(EMAIL, 5L));
    }

    @Test
    void revenueRequiresValidPeriod() {
        Instant now = Instant.parse("2026-01-10T10:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> service.revenue(EMAIL, now, now));
    }
}

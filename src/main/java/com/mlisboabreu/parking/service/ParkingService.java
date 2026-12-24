package com.mlisboabreu.parking.service;

import com.mlisboabreu.parking.dto.Dtos.RevenueResponse;
import com.mlisboabreu.parking.dto.Dtos.VehicleRequest;
import com.mlisboabreu.parking.entity.AppUser;
import com.mlisboabreu.parking.entity.ParkingSession;
import com.mlisboabreu.parking.entity.Vehicle;
import com.mlisboabreu.parking.exception.ConflictException;
import com.mlisboabreu.parking.exception.ResourceNotFoundException;
import com.mlisboabreu.parking.repository.ParkingSessionRepository;
import com.mlisboabreu.parking.repository.UserRepository;
import com.mlisboabreu.parking.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ParkingService {

    private final UserRepository users;
    private final VehicleRepository vehicles;
    private final ParkingSessionRepository sessions;
    private final FeeCalculator feeCalculator;
    private final Clock clock;

    public ParkingService(UserRepository users, VehicleRepository vehicles,
                          ParkingSessionRepository sessions, FeeCalculator feeCalculator, Clock clock) {
        this.users = users;
        this.vehicles = vehicles;
        this.sessions = sessions;
        this.feeCalculator = feeCalculator;
        this.clock = clock;
    }

    public Vehicle registerVehicle(String ownerEmail, VehicleRequest request) {
        String plate = request.plate().toUpperCase();
        if (vehicles.existsByPlate(plate)) {
            throw new ConflictException("Plate already registered");
        }
        AppUser owner = users.findByEmail(ownerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return vehicles.save(new Vehicle(plate, request.model(), owner));
    }

    @Transactional(readOnly = true)
    public List<Vehicle> listVehicles(String ownerEmail) {
        return vehicles.findByOwnerEmailOrderById(ownerEmail);
    }

    public ParkingSession enter(String ownerEmail, Long vehicleId) {
        Vehicle vehicle = vehicles.findByIdAndOwnerEmail(vehicleId, ownerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        if (sessions.existsByVehicleIdAndExitTimeIsNull(vehicleId)) {
            throw new ConflictException("Vehicle is already parked");
        }
        return sessions.save(new ParkingSession(vehicle, clock.instant()));
    }

    public ParkingSession exit(String ownerEmail, Long sessionId) {
        ParkingSession session = sessions.findByIdAndOwnerEmail(sessionId, ownerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        if (!session.isOpen()) {
            throw new ConflictException("Session is already closed");
        }
        Instant now = clock.instant();
        session.close(now, feeCalculator.calculate(session.getEntryTime(), now));
        return session;
    }

    @Transactional(readOnly = true)
    public List<ParkingSession> listSessions(String ownerEmail) {
        return sessions.findAllByOwnerEmail(ownerEmail);
    }

    @Transactional(readOnly = true)
    public RevenueResponse revenue(String ownerEmail, Instant from, Instant to) {
        if (!to.isAfter(from)) {
            throw new IllegalArgumentException("'to' must be after 'from'");
        }
        return new RevenueResponse(from, to, sessions.sumFeesByOwnerBetween(ownerEmail, from, to));
    }
}

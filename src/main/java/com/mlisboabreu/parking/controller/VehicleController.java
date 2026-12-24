package com.mlisboabreu.parking.controller;

import com.mlisboabreu.parking.dto.Dtos.SessionResponse;
import com.mlisboabreu.parking.dto.Dtos.VehicleRequest;
import com.mlisboabreu.parking.dto.Dtos.VehicleResponse;
import com.mlisboabreu.parking.service.ParkingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/vehicles")
public class VehicleController {

    private final ParkingService parking;

    public VehicleController(ParkingService parking) {
        this.parking = parking;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request, Authentication auth) {
        return VehicleResponse.from(parking.registerVehicle(auth.getName(), request));
    }

    @GetMapping
    public List<VehicleResponse> list(Authentication auth) {
        return parking.listVehicles(auth.getName()).stream().map(VehicleResponse::from).toList();
    }

    @PostMapping("/{vehicleId}/entry")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse enter(@PathVariable Long vehicleId, Authentication auth) {
        return SessionResponse.from(parking.enter(auth.getName(), vehicleId));
    }
}

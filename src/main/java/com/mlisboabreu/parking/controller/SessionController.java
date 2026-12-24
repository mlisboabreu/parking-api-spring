package com.mlisboabreu.parking.controller;

import com.mlisboabreu.parking.dto.Dtos.RevenueResponse;
import com.mlisboabreu.parking.dto.Dtos.SessionResponse;
import com.mlisboabreu.parking.service.ParkingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/sessions")
public class SessionController {

    private final ParkingService parking;

    public SessionController(ParkingService parking) {
        this.parking = parking;
    }

    @GetMapping
    public List<SessionResponse> list(Authentication auth) {
        return parking.listSessions(auth.getName()).stream().map(SessionResponse::from).toList();
    }

    @PostMapping("/{sessionId}/exit")
    public SessionResponse exit(@PathVariable Long sessionId, Authentication auth) {
        return SessionResponse.from(parking.exit(auth.getName(), sessionId));
    }

    @GetMapping("/revenue")
    public RevenueResponse revenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            Authentication auth) {
        return parking.revenue(auth.getName(), from, to);
    }
}

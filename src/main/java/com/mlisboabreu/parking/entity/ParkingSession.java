package com.mlisboabreu.parking.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "parking_sessions")
public class ParkingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(nullable = false)
    private Instant entryTime;

    private Instant exitTime;

    @Column(precision = 10, scale = 2)
    private BigDecimal fee;

    protected ParkingSession() {
    }

    public ParkingSession(Vehicle vehicle, Instant entryTime) {
        this.vehicle = vehicle;
        this.entryTime = entryTime;
    }

    public void close(Instant exitTime, BigDecimal fee) {
        this.exitTime = exitTime;
        this.fee = fee;
    }

    public boolean isOpen() { return exitTime == null; }

    public Long getId() { return id; }
    public Vehicle getVehicle() { return vehicle; }
    public Instant getEntryTime() { return entryTime; }
    public Instant getExitTime() { return exitTime; }
    public BigDecimal getFee() { return fee; }
}

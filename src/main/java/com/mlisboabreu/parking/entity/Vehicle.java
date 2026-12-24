package com.mlisboabreu.parking.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String plate;

    @Column(nullable = false, length = 60)
    private String model;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    protected Vehicle() {
    }

    public Vehicle(String plate, String model, AppUser owner) {
        this.plate = plate;
        this.model = model;
        this.owner = owner;
    }

    public Long getId() { return id; }
    public String getPlate() { return plate; }
    public String getModel() { return model; }
    public AppUser getOwner() { return owner; }
}

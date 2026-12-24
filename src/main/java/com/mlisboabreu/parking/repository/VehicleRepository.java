package com.mlisboabreu.parking.repository;

import com.mlisboabreu.parking.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByOwnerEmailOrderById(String email);

    Optional<Vehicle> findByIdAndOwnerEmail(Long id, String email);

    boolean existsByPlate(String plate);
}

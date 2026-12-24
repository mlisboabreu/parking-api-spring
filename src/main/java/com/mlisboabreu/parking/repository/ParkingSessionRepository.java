package com.mlisboabreu.parking.repository;

import com.mlisboabreu.parking.entity.ParkingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ParkingSessionRepository extends JpaRepository<ParkingSession, Long> {

    boolean existsByVehicleIdAndExitTimeIsNull(Long vehicleId);

    @Query("""
            select s from ParkingSession s
            join fetch s.vehicle v
            where s.id = :id and v.owner.email = :email
            """)
    Optional<ParkingSession> findByIdAndOwnerEmail(@Param("id") Long id, @Param("email") String email);

    @Query("""
            select s from ParkingSession s
            join fetch s.vehicle v
            where v.owner.email = :email
            order by s.entryTime desc
            """)
    List<ParkingSession> findAllByOwnerEmail(@Param("email") String email);

    @Query("""
            select coalesce(sum(s.fee), 0) from ParkingSession s
            join s.vehicle v
            where v.owner.email = :email
              and s.exitTime is not null
              and s.exitTime >= :from and s.exitTime < :to
            """)
    BigDecimal sumFeesByOwnerBetween(@Param("email") String email,
                                     @Param("from") Instant from,
                                     @Param("to") Instant to);
}

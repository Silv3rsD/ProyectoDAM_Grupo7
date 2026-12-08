package com.example.demo.repository;

/**
 * Al hacer extend de JpaRepository, Spring genera solo las consultas básicas (guardar, buscar por VIN...).
 * findByLicensePlateAndReviewStatus se usa con APPROVED en la búsqueda pública:
 * un vehículo pendiente o rechazado nunca se devuelve.
 */

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.ReviewStatus;
import com.example.demo.model.Vehicle;

public interface VehicleRepository extends JpaRepository<Vehicle, String> {

    Optional<Vehicle> findByLicensePlateAndReviewStatus(String licensePlate, ReviewStatus reviewStatus);

    Optional<Vehicle> findByLicensePlate(String licensePlate);

    boolean existsByLicensePlate(String licensePlate);

    List<Vehicle> findAllByOrderByCreatedAtAsc();

    List<Vehicle> findByReviewStatusOrderByCreatedAtAsc(ReviewStatus reviewStatus);
}
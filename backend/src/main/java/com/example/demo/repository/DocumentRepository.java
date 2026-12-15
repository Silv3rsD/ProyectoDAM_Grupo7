package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.Document;

public interface DocumentRepository extends JpaRepository<Document, Long> {

	List<Document> findByTechnicianUserId(Long technicianUserId);

	List<Document> findByVehicleVin(String vehicleVin);

	List<Document> findByItvId(Integer itvId);

	List<Document> findByFineId(Integer fineId);

	List<Document> findByRepairId(Integer repairId);

	List<Document> findByOtherRecordId(Integer otherRecordId);
}
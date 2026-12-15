package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import com.example.demo.model.HistoryRecord;
import com.example.demo.model.ReviewStatus;

@NoRepositoryBean
public interface HistoryRecordRepository<T extends HistoryRecord> extends JpaRepository<T, Integer> {

	List<T> findByReviewStatus(ReviewStatus reviewStatus);

	// Lo usará la consulta pública del historial (solo APPROVED)
	List<T> findByVehicleVinAndReviewStatus(String vehicleVin, ReviewStatus reviewStatus);
}
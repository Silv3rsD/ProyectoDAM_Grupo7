package com.example.demo.model;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "itv")
public class ItvRecord extends HistoryRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "inspection_id")
	private Integer id;

	@Column(name = "inspection_date")
	private LocalDate inspectionDate;

	private Boolean completed;

	@Column(name = "next_inspection_date")
	private LocalDate nextInspectionDate;

	@Column(length = 30)
	private String result;

	@Column(name = "recorded_mileage")
	private Integer recordedMileage;

	protected ItvRecord() {}

	public ItvRecord(String vin, Long submittedBy, LocalDate inspectionDate, Boolean completed,
			LocalDate nextInspectionDate, String result, Integer recordedMileage) {
		super(vin, submittedBy);
		update(inspectionDate, completed, nextInspectionDate, result, recordedMileage);
	}

	public void update(LocalDate inspectionDate, Boolean completed, LocalDate nextInspectionDate, String result,
			Integer recordedMileage) {
		this.inspectionDate = inspectionDate;
		this.completed = completed;
		this.nextInspectionDate = nextInspectionDate;
		this.result = result;
		this.recordedMileage = recordedMileage;
	}

	@Override
	public Integer getRecordId() { return id; }

	@Override
	public RecordType getType() { return RecordType.ITV; }

	@Override
	public Map<String, Object> data() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("inspectionDate", inspectionDate);
		m.put("completed", completed);
		m.put("nextInspectionDate", nextInspectionDate);
		m.put("result", result);
		m.put("recordedMileage", recordedMileage);
		return m;
	}
}
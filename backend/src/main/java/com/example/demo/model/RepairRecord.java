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
@Table(name = "repairs")
public class RepairRecord extends HistoryRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "repair_id")
	private Integer id;

	@Column(name = "repair_type", nullable = false, length = 100)
	private String repairType;

	private Boolean completed;

	@Column(columnDefinition = "TEXT")
	private String reason;

	@Column(name = "repair_date")
	private LocalDate repairDate;

	@Column(length = 100)
	private String workshop;

	protected RepairRecord() {}

	public RepairRecord(String vin, Long submittedBy, String repairType, Boolean completed, String reason,
			LocalDate repairDate, String workshop) {
		super(vin, submittedBy);
		update(repairType, completed, reason, repairDate, workshop);
	}

	public void update(String repairType, Boolean completed, String reason, LocalDate repairDate, String workshop) {
		this.repairType = repairType;
		this.completed = completed;
		this.reason = reason;
		this.repairDate = repairDate;
		this.workshop = workshop;
	}

	@Override
	public Integer getRecordId() { return id; }

	@Override
	public RecordType getType() { return RecordType.REPAIR; }

	@Override
	public Map<String, Object> data() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("repairType", repairType);
		m.put("completed", completed);
		m.put("reason", reason);
		m.put("repairDate", repairDate);
		m.put("workshop", workshop);
		return m;
	}
}
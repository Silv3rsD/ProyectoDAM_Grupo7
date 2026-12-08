package com.example.demo.model;

import java.math.BigDecimal;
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
@Table(name = "fines")
public class FineRecord extends HistoryRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "fine_id")
	private Integer id;

	@Column(name = "fine_number", nullable = false, length = 50)
	private String fineNumber;

	@Column(length = 100)
	private String description;

	private Boolean completed;

	@Column(name = "fine_date")
	private LocalDate fineDate;

	@Column(precision = 10, scale = 2)
	private BigDecimal amount;

	protected FineRecord() {}

	public FineRecord(String vin, Long submittedBy, String fineNumber, String description, Boolean completed,
			LocalDate fineDate, BigDecimal amount) {
		super(vin, submittedBy);
		update(fineNumber, description, completed, fineDate, amount);
	}

	public void update(String fineNumber, String description, Boolean completed, LocalDate fineDate,
			BigDecimal amount) {
		this.fineNumber = fineNumber;
		this.description = description;
		this.completed = completed;
		this.fineDate = fineDate;
		this.amount = amount;
	}

	@Override
	public Integer getRecordId() { return id; }

	@Override
	public RecordType getType() { return RecordType.FINE; }

	@Override
	public Map<String, Object> data() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("fineNumber", fineNumber);
		m.put("description", description);
		m.put("completed", completed);
		m.put("fineDate", fineDate);
		m.put("amount", amount);
		return m;
	}
}
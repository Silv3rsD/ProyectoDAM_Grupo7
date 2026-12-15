package com.example.demo.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "others")
public class OtherRecord extends HistoryRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "other_record_id")
	private Integer id;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(name = "record_date", nullable = false, updatable = false)
	private LocalDateTime recordDate = LocalDateTime.now();

	protected OtherRecord() {}

	public OtherRecord(String vin, Long submittedBy, String description) {
		super(vin, submittedBy);
		this.description = description;
	}

	public void update(String description) {
		this.description = description;
	}

	@Override
	public Integer getRecordId() { return id; }

	@Override
	public RecordType getType() { return RecordType.OTHER; }

	@Override
	public Map<String, Object> data() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("description", description);
		m.put("recordDate", recordDate);
		return m;
	}
}
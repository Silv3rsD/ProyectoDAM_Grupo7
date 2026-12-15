package com.example.demo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.DocumentResponse;
import com.example.demo.dto.FineRequest;
import com.example.demo.dto.ItvRequest;
import com.example.demo.dto.OtherRequest;
import com.example.demo.dto.RecordResponse;
import com.example.demo.dto.RepairRequest;
import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.model.Document;
import com.example.demo.model.HistoryRecord;
import com.example.demo.model.RecordType;
import com.example.demo.model.ReviewStatus;
import com.example.demo.model.User;
import com.example.demo.repository.DocumentRepository;
import com.example.demo.repository.FineRecordRepository;
import com.example.demo.repository.HistoryRecordRepository;
import com.example.demo.repository.ItvRecordRepository;
import com.example.demo.repository.OtherRecordRepository;
import com.example.demo.repository.RepairRecordRepository;
import com.example.demo.repository.UserRepository;

/**
 * Gestión administrativa del historial: cola de revisión, decisión, edición y borrado.
 * Todas las operaciones exigen un ADMIN activo.
 */
@Service
public class AdminRecordService {

	private final ItvRecordRepository itvs;
	private final FineRecordRepository fines;
	private final RepairRecordRepository repairs;
	private final OtherRecordRepository others;
	private final DocumentRepository documents;
	private final UserRepository users;
	private final AccountGuard guard;

	public AdminRecordService(ItvRecordRepository itvs, FineRecordRepository fines, RepairRecordRepository repairs,
			OtherRecordRepository others, DocumentRepository documents, UserRepository users, AccountGuard guard) {
		this.itvs = itvs;
		this.fines = fines;
		this.repairs = repairs;
		this.others = others;
		this.documents = documents;
		this.users = users;
		this.guard = guard;
	}

	@Transactional(readOnly = true)
	public List<RecordResponse> list(String adminUsername, ReviewStatus status, RecordType type) {
		guard.requireAdmin(adminUsername);
		Comparator<HistoryRecord> byId = Comparator.comparing(HistoryRecord::getRecordId);
		List<RecordType> types = type == null ? List.of(RecordType.values()) : List.of(type);
		List<RecordResponse> result = new ArrayList<>();
		for (RecordType t : types) {
			repo(t).findByReviewStatus(status).stream().sorted(byId)
					.forEach(r -> result.add(toResponse(r, false)));
		}
		return result;
	}

	@Transactional(readOnly = true)
	public RecordResponse detail(String adminUsername, RecordType type, Integer id) {
		guard.requireAdmin(adminUsername);
		return toResponse(find(type, id), true);
	}

	@Transactional
	public RecordResponse decide(String adminUsername, RecordType type, Integer id, ReviewDecisionRequest req) {
		User admin = guard.requireAdmin(adminUsername);
		HistoryRecord record = find(type, id);
		if (record.getReviewStatus() != ReviewStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El registro ya fue revisado");
		}
		String note = ReviewRules.checkedNote(req);
		record.review(req.decision(), admin.getId(), note);
		return toResponse(record, true);
	}

	@Transactional
	public RecordResponse updateItv(String adminUsername, Integer id, ItvRequest req) {
		guard.requireAdmin(adminUsername);
		RecordRules.checkItvDates(req.inspectionDate(), req.nextInspectionDate());
		var record = itvs.findById(id).orElseThrow(RecordRules::notFound);
		record.update(req.inspectionDate(), req.completed(), req.nextInspectionDate(), req.result().trim(),
				req.recordedMileage());
		return toResponse(record, true);
	}

	@Transactional
	public RecordResponse updateFine(String adminUsername, Integer id, FineRequest req) {
		guard.requireAdmin(adminUsername);
		var record = fines.findById(id).orElseThrow(RecordRules::notFound);
		record.update(req.fineNumber().trim(), clean(req.description()), req.completed(), req.fineDate(),
				req.amount());
		return toResponse(record, true);
	}

	@Transactional
	public RecordResponse updateRepair(String adminUsername, Integer id, RepairRequest req) {
		guard.requireAdmin(adminUsername);
		var record = repairs.findById(id).orElseThrow(RecordRules::notFound);
		record.update(req.repairType().trim(), req.completed(), clean(req.reason()), req.repairDate(),
				clean(req.workshop()));
		return toResponse(record, true);
	}

	@Transactional
	public RecordResponse updateOther(String adminUsername, Integer id, OtherRequest req) {
		guard.requireAdmin(adminUsername);
		var record = others.findById(id).orElseThrow(RecordRules::notFound);
		record.update(req.description().trim());
		return toResponse(record, true);
	}

	/** Si el registro tiene documentos, la BD lo impide (clave foránea) y se responde 409. */
	@Transactional
	public void delete(String adminUsername, RecordType type, Integer id) {
		guard.requireAdmin(adminUsername);
		find(type, id);
		try {
			repo(type).deleteById(id);
			repo(type).flush();
		} catch (DataIntegrityViolationException e) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El registro tiene documentos asociados");
		}
	}

	private HistoryRecordRepository<? extends HistoryRecord> repo(RecordType type) {
		return switch (type) {
			case ITV -> itvs;
			case FINE -> fines;
			case REPAIR -> repairs;
			case OTHER -> others;
		};
	}

	private HistoryRecord find(RecordType type, Integer id) {
		return repo(type).findById(id).orElseThrow(RecordRules::notFound);
	}

	private RecordResponse toResponse(HistoryRecord r, boolean withDocuments) {
		String author = users.findById(r.getSubmittedBy()).map(User::getUsername).orElse(null);
		return RecordResponse.from(r, author, withDocuments ? documentsOf(r) : List.of());
	}

	private List<DocumentResponse> documentsOf(HistoryRecord r) {
		Integer id = r.getRecordId();
		List<Document> docs = switch (r.getType()) {
			case ITV -> documents.findByItvId(id);
			case FINE -> documents.findByFineId(id);
			case REPAIR -> documents.findByRepairId(id);
			case OTHER -> documents.findByOtherRecordId(id);
		};
		return docs.stream().map(DocumentResponse::from).toList();
	}

	private static String clean(String s) {
		return (s == null || s.isBlank()) ? null : s.trim();
	}
}
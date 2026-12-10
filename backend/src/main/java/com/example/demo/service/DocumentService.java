
package com.example.demo.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Document;
import com.example.demo.model.HistoryRecord;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.model.Vehicle;
import com.example.demo.repository.DocumentRepository;
import com.example.demo.repository.FineRecordRepository;
import com.example.demo.repository.ItvRecordRepository;
import com.example.demo.repository.OtherRecordRepository;
import com.example.demo.repository.RepairRecordRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.VehicleRepository;
import com.example.demo.service.FileStorageService.StoredFile;

@Service
public class DocumentService {

    private final DocumentRepository documents;
    private final UserRepository users;
    private final VehicleRepository vehicles;
    private final ItvRecordRepository itvs;
    private final FineRecordRepository fines;
    private final RepairRecordRepository repairs;
    private final OtherRecordRepository others;
    private final FileStorageService storage;
    private final AccountGuard guard;

    public DocumentService(DocumentRepository documents, UserRepository users, VehicleRepository vehicles,
            ItvRecordRepository itvs, FineRecordRepository fines, RepairRecordRepository repairs,
            OtherRecordRepository others, FileStorageService storage, AccountGuard guard) {
        this.documents = documents;
        this.users = users;
        this.vehicles = vehicles;
        this.itvs = itvs;
        this.fines = fines;
        this.repairs = repairs;
        this.others = others;
        this.storage = storage;
        this.guard = guard;
    }

    /**
     * Guarda el archivo en disco y sus metadatos en MySQL. El autor lo decide el
     * backend (nunca el cliente). Si la transacción acaba sin commit (error al
     * guardar o fallo posterior en la operación que lo llamó), se borra el archivo.
     */
    @Transactional
    public Document store(MultipartFile file, Long uploaderUserId, DocumentTarget target) {
        StoredFile stored = storage.store(file);
        String key = stored.storageKey();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    storage.delete(key);
                }
            }
        });
        return documents.saveAndFlush(new Document(uploaderUserId, stored, target));
    }

    /**
     * Adjunta un documento a un vehículo. Solo puede hacerlo un ADMIN o el usuario que
     * propuso el vehículo (los vehículos cargados por seed, sin autor, solo los ADMIN).
     */
    @Transactional
    public Document uploadForVehicle(MultipartFile file, String username, String rawVin) {
        User user = guard.requireActive(username);
        Vehicle vehicle = vehicles.findById(VehicleRules.normalizeVin(rawVin))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado"));

        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isOwner = user.getId().equals(vehicle.getCreatedBy());
        if (!isAdmin && !isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes adjuntar documentos a este vehículo");
        }
        return store(file, user.getId(), DocumentTarget.vehicle(vehicle.getVin()));
    }

    /**
     * Adjunta un documento a un registro del historial (ITV, multa, reparación u otro).
     * Solo puede hacerlo un ADMIN o quien aportó el registro.
     */
    @Transactional
    public Document uploadForRecord(MultipartFile file, String username, DocumentTarget target) {
        User user = guard.requireActive(username);
        HistoryRecord record = findRecord(target);

        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isAuthor = user.getId().equals(record.getSubmittedBy());
        if (!isAdmin && !isAuthor) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes adjuntar documentos a este registro");
        }
        return store(file, user.getId(), target);
    }

    private HistoryRecord findRecord(DocumentTarget t) {
        if (t.itvId() != null) {
            return itvs.findById(t.itvId()).orElseThrow(RecordRules::notFound);
        }
        if (t.fineId() != null) {
            return fines.findById(t.fineId()).orElseThrow(RecordRules::notFound);
        }
        if (t.repairId() != null) {
            return repairs.findById(t.repairId()).orElseThrow(RecordRules::notFound);
        }
        if (t.otherRecordId() != null) {
            return others.findById(t.otherRecordId()).orElseThrow(RecordRules::notFound);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Destino no válido");
    }

    /** Devuelve el documento solo si quien pregunta es ADMIN o quien lo subió. */
    @Transactional(readOnly = true)
    public Document getAuthorized(Long id, String username) {
        User user = users.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (!user.isEnabled() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cuenta no activa");
        }

        Document doc = documents.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento no encontrado"));

        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isUploader = doc.getUploaderUserId().equals(user.getId());
        if (!isAdmin && !isUploader) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a este documento");
        }
        return doc;
    }
}

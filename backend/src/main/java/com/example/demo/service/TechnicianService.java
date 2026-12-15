
package com.example.demo.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.DocumentResponse;
import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.dto.TechnicianRegisterRequest;
import com.example.demo.dto.TechnicianResponse;
import com.example.demo.model.AccountStatus;
import com.example.demo.model.ReviewStatus;
import com.example.demo.model.Role;
import com.example.demo.model.TechnicianProfile;
import com.example.demo.model.User;
import com.example.demo.repository.DocumentRepository;
import com.example.demo.repository.TechnicianProfileRepository;
import com.example.demo.repository.UserRepository;

/**
 * Alta de técnicos y su revisión por un ADMIN.
 */
@Service
public class TechnicianService {

    private final AuthService auth;
    private final UserRepository users;
    private final TechnicianProfileRepository profiles;
    private final DocumentRepository documents;
    private final DocumentService documentService;

    public TechnicianService(AuthService auth, UserRepository users, TechnicianProfileRepository profiles,
            DocumentRepository documents, DocumentService documentService) {
        this.auth = auth;
        this.users = users;
        this.profiles = profiles;
        this.documents = documents;
        this.documentService = documentService;
    }

    /**
     * Crea la cuenta TECHNICIAN en PENDING, su perfil y guarda los documentos.
     * Todo en una transacción: si algo falla, no queda nada creado.
     */
    @Transactional
    public void register(TechnicianRegisterRequest req, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes adjuntar al menos un documento");
        }

        User user = auth.createUser(req.username(), req.email(), req.password(), Role.TECHNICIAN,
                AccountStatus.PENDING);
        profiles.saveAndFlush(
                new TechnicianProfile(user.getId(), req.workshopName().trim(), req.accreditationNumber().trim()));

        for (MultipartFile file : files) {
            documentService.store(file, user.getId(), DocumentTarget.technician(user.getId()));
        }
    }

    @Transactional(readOnly = true)
    public List<TechnicianResponse> list(AccountStatus status) {
        List<User> technicians = status == null ? users.findByRole(Role.TECHNICIAN)
                : users.findByRoleAndAccountStatus(Role.TECHNICIAN, status);
        return technicians.stream().map(u -> toResponse(u, false)).toList();
    }

    @Transactional(readOnly = true)
    public TechnicianResponse detail(Long id) {
        return toResponse(findTechnician(id), true);
    }

    /**
     * Aprueba (cuenta ACTIVE) o rechaza (cuenta REJECTED) una solicitud PENDING.
     * Guarda quién decidió, cuándo y el motivo. El admin sale de la sesión, nunca del JSON.
     */
    @Transactional
    public TechnicianResponse decide(Long id, String adminUsername, ReviewDecisionRequest req) {
        User admin = users.findByUsernameOrEmail(adminUsername, adminUsername)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (admin.getRole() != Role.ADMIN || !admin.isEnabled() || admin.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un administrador activo puede decidir");
        }

        User technician = findTechnician(id);
        TechnicianProfile profile = profiles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));

        if (technician.getAccountStatus() != AccountStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud ya fue resuelta");
        }

        ReviewStatus decision = req.decision();
        String note = (req.note() == null || req.note().isBlank()) ? null : req.note().trim();

        if (decision == ReviewStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La decisión debe ser APPROVED o REJECTED");
        }
        if (decision == ReviewStatus.REJECTED && note == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el motivo del rechazo");
        }

        technician.setAccountStatus(decision == ReviewStatus.APPROVED ? AccountStatus.ACTIVE : AccountStatus.REJECTED);
        profile.review(admin.getId(), note);

        return toResponse(technician, true);
    }

    private User findTechnician(Long id) {
        return users.findById(id).filter(u -> u.getRole() == Role.TECHNICIAN)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Técnico no encontrado"));
    }

    private TechnicianResponse toResponse(User user, boolean withDocuments) {
        TechnicianProfile profile = profiles.findById(user.getId()).orElse(null);
        List<DocumentResponse> docs = withDocuments
                ? documents.findByTechnicianUserId(user.getId()).stream().map(DocumentResponse::from).toList()
                : List.of();

        return new TechnicianResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                profile == null ? null : profile.getWorkshopName(),
                profile == null ? null : profile.getAccreditationNumber(),
                user.getAccountStatus().name(),
                profile == null ? null : profile.getReviewNote(),
                profile == null ? null : profile.getReviewedAt(),
                docs);
    }
}

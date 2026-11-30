package com.vms.backend.modules.documents.service;

import com.vms.backend.common.exception.BusinessException;
import com.vms.backend.modules.documents.dto.VehicleDocumentResponse;
import com.vms.backend.modules.documents.entity.DocumentType;
import com.vms.backend.modules.documents.entity.VehicleDocument;
import com.vms.backend.modules.documents.repository.VehicleDocumentRepository;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.vms.backend.modules.documents.entity.DocumentDeletionTask;
import com.vms.backend.modules.documents.repository.DocumentDeletionTaskRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class VehicleDocumentService {

    private static final int EXPIRING_SOON_DAYS = 30;

    private final VehicleDocumentRepository documentRepository;
    private final VehicleRepository vehicleRepository;
    private final CloudinaryStorageService storageService;
    private final DocumentDeletionTaskRepository deletionTaskRepository;

    public VehicleDocumentService(
            VehicleDocumentRepository documentRepository,
            VehicleRepository vehicleRepository,
            CloudinaryStorageService storageService,
            DocumentDeletionTaskRepository deletionTaskRepository) {
        this.documentRepository = documentRepository;
        this.vehicleRepository = vehicleRepository;
        this.storageService = storageService;
        this.deletionTaskRepository = deletionTaskRepository;
    }

    public VehicleDocumentResponse uploadDocument(
            Long vehicleId,
            MultipartFile file,
            DocumentType documentType,
            LocalDate issueDate,
            LocalDate expiryDate) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .filter(v -> v.getArchivedAt() == null)
                .orElseThrow(() -> new BusinessException("Active vehicle not found."));

        validateDates(issueDate, expiryDate);

        if (documentType == null) {
            throw new BusinessException("Document type is required.");
        }

        CloudinaryStorageService.StoredFile uploaded = storageService.uploadFile(file);

        try {
            VehicleDocument document = new VehicleDocument();
            document.setVehicle(vehicle);
            document.setDocumentType(documentType);
            document.setFileName(file.getOriginalFilename());
            document.setFileUrl(uploaded.secureUrl());
            document.setPublicId(uploaded.publicId());
            document.setResourceType(uploaded.resourceType());
            document.setIssueDate(issueDate);
            document.setExpiryDate(expiryDate);

            VehicleDocument saved = documentRepository.save(document);

            return toResponse(saved);

        } catch (RuntimeException exception) {
            try {
                storageService.deleteFile(
                        uploaded.publicId(),
                        uploaded.resourceType());
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<VehicleDocumentResponse> getVehicleDocuments(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new BusinessException("Vehicle not found.");
        }

        return documentRepository.findByVehicleId(vehicleId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public void deleteDocument(Long documentId) {

        VehicleDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new BusinessException("Document not found."));

        DocumentDeletionTask task = new DocumentDeletionTask();
        task.setPublicId(document.getPublicId());
        task.setResourceType(document.getResourceType());

        deletionTaskRepository.save(task);

        documentRepository.delete(document);
    }

    private void validateDates(
            LocalDate issueDate,
            LocalDate expiryDate) {
        if (issueDate != null && expiryDate != null
                && expiryDate.isBefore(issueDate)) {
            throw new BusinessException(
                    "Expiry date cannot be before issue date.");
        }
    }

    private VehicleDocumentResponse toResponse(VehicleDocument document) {
        return new VehicleDocumentResponse(
                document.getId(),
                document.getVehicle().getId(),
                document.getDocumentType(),
                document.getFileName(),
                document.getFileUrl(),
                document.getIssueDate(),
                document.getExpiryDate(),
                calculateExpiryStatus(document.getExpiryDate()),
                document.getCreatedAt());
    }

    private String calculateExpiryStatus(LocalDate expiryDate) {
        if (expiryDate == null) {
            return "NO_EXPIRY";
        }

        LocalDate today = LocalDate.now();

        if (expiryDate.isBefore(today)) {
            return "EXPIRED";
        }

        if (!expiryDate.isAfter(today.plusDays(EXPIRING_SOON_DAYS))) {
            return "EXPIRING_SOON";
        }

        return "VALID";
    }
}
package com.vms.backend.modules.documents.dto;

import com.vms.backend.modules.documents.entity.DocumentType;

import java.time.Instant;
import java.time.LocalDate;

public record VehicleDocumentResponse(
        Long id,
        Long vehicleId,
        DocumentType documentType,
        String fileName,
        String fileUrl,
        LocalDate issueDate,
        LocalDate expiryDate,
        String expiryStatus,
        Instant createdAt
) {
}
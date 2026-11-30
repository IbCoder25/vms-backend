package com.vms.backend.modules.documents.controller;

import com.vms.backend.common.response.ApiResponse;
import com.vms.backend.modules.documents.dto.VehicleDocumentResponse;
import com.vms.backend.modules.documents.entity.DocumentType;
import com.vms.backend.modules.documents.service.VehicleDocumentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
public class VehicleDocumentController {

    private final VehicleDocumentService documentService;

    public VehicleDocumentController(
            VehicleDocumentService documentService
    ) {
        this.documentService = documentService;
    }

    // POST: Upload a document for a vehicle.
    @PostMapping(
            value = "/vehicles/{vehicleId}/documents",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VehicleDocumentResponse> uploadDocument(
            @PathVariable Long vehicleId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam(required = false) LocalDate issueDate,
            @RequestParam(required = false) LocalDate expiryDate
    ) {

        VehicleDocumentResponse document =
                documentService.uploadDocument(
                        vehicleId,
                        file,
                        documentType,
                        issueDate,
                        expiryDate
                );

        return ApiResponse.success(
                "Vehicle document uploaded successfully.",
                document
        );
    }

    // GET: Retrieve all documents belonging to a vehicle.
    @GetMapping("/vehicles/{vehicleId}/documents")
    public ApiResponse<List<VehicleDocumentResponse>> getVehicleDocuments(
            @PathVariable Long vehicleId
    ) {

        List<VehicleDocumentResponse> documents =
                documentService.getVehicleDocuments(vehicleId);

        return ApiResponse.success(
                "Vehicle documents retrieved successfully.",
                documents
        );
    }

    // DELETE: Delete a vehicle document.
    @DeleteMapping("/documents/{documentId}")
    public ApiResponse<Void> deleteDocument(
            @PathVariable Long documentId
    ) {

        documentService.deleteDocument(documentId);

        return ApiResponse.success(
                "Vehicle document deleted successfully.",
                null
        );
    }
}
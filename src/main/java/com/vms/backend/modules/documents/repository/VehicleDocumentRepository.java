package com.vms.backend.modules.documents.repository;

import com.vms.backend.modules.documents.entity.DocumentType;
import com.vms.backend.modules.documents.entity.VehicleDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VehicleDocumentRepository
        extends JpaRepository<VehicleDocument, Long> {

    List<VehicleDocument> findByVehicleId(Long vehicleId);

    List<VehicleDocument> findByVehicleIdAndDocumentType(
            Long vehicleId,
            DocumentType documentType
    );

    boolean existsByPublicId(String publicId);
}
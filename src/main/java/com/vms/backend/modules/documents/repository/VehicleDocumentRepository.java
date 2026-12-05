package com.vms.backend.modules.documents.repository;

import com.vms.backend.modules.documents.entity.DocumentType;
import com.vms.backend.modules.documents.entity.VehicleDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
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

    @Query("""
        SELECT COUNT(d)
        FROM VehicleDocument d
        WHERE d.vehicle.archivedAt IS NULL
        """)
    long countForActiveVehicles();

    @Query("""
        SELECT COUNT(d)
        FROM VehicleDocument d
        WHERE d.vehicle.archivedAt IS NULL
          AND d.expiryDate < :date
        """)
    long countExpiredForActiveVehicles(@Param("date") LocalDate date);

    @Query("""
        SELECT COUNT(d)
        FROM VehicleDocument d
        WHERE d.vehicle.archivedAt IS NULL
          AND d.expiryDate >= :startDate
          AND d.expiryDate <= :endDate
        """)
    long countExpiringSoonForActiveVehicles(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
        SELECT COUNT(d)
        FROM VehicleDocument d
        WHERE d.vehicle.archivedAt IS NULL
          AND d.expiryDate IS NULL
        """)
    long countWithoutExpiryForActiveVehicles();

    @Query("""
        SELECT COUNT(d)
        FROM VehicleDocument d
        WHERE d.vehicle.archivedAt IS NULL
          AND d.expiryDate > :date
        """)
    long countValidForActiveVehicles(@Param("date") LocalDate date);
}
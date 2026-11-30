
package com.vms.backend.modules.documents.service;

import com.vms.backend.modules.documents.dto.VehicleDocumentResponse;
import com.vms.backend.modules.documents.entity.DocumentDeletionTask;
import com.vms.backend.modules.documents.entity.DocumentType;
import com.vms.backend.modules.documents.entity.VehicleDocument;
import com.vms.backend.modules.documents.repository.DocumentDeletionTaskRepository;
import com.vms.backend.modules.documents.repository.VehicleDocumentRepository;
import com.vms.backend.modules.vehicles.entity.Vehicle;
import com.vms.backend.modules.vehicles.repository.VehicleRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleDocumentServiceTest {

        @Mock
        private VehicleDocumentRepository documentRepository;

        @Mock
        private VehicleRepository vehicleRepository;

        @Mock
        private CloudinaryStorageService storageService;

        @Mock
        private DocumentDeletionTaskRepository deletionTaskRepository;

        @InjectMocks
        private VehicleDocumentService documentService;

        @Test
        void uploadDocumentShouldSaveDocumentSuccessfully() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 1L);

                when(vehicleRepository.findById(1L))
                                .thenReturn(Optional.of(vehicle));

                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "registration.pdf",
                                "application/pdf",
                                "test document".getBytes());

                CloudinaryStorageService.StoredFile storedFile = new CloudinaryStorageService.StoredFile(
                                "https://cloudinary.com/document.pdf",
                                "vms/vehicle-documents/document",
                                "raw");

                when(storageService.uploadFile(file)).thenReturn(storedFile);

                when(documentRepository.save(any(VehicleDocument.class)))
                                .thenAnswer(invocation -> {
                                        VehicleDocument document = invocation.getArgument(0);
                                        ReflectionTestUtils.setField(document, "id", 10L);
                                        ReflectionTestUtils.setField(
                                                        document, "createdAt", Instant.now());
                                        return document;
                                });

                VehicleDocumentResponse response = documentService.uploadDocument(
                                1L,
                                file,
                                DocumentType.REGISTRATION,
                                LocalDate.of(2026, 1, 1),
                                LocalDate.now().plusDays(90));

                assertNotNull(response);
                assertEquals(10L, response.id());
                assertEquals(1L, response.vehicleId());
                assertEquals(DocumentType.REGISTRATION, response.documentType());
                assertEquals("registration.pdf", response.fileName());
                assertEquals("VALID", response.expiryStatus());

                verify(storageService).uploadFile(file);
                verify(documentRepository).save(any(VehicleDocument.class));
        }

        @Test
        void uploadDocumentShouldRejectUnknownVehicle() {

                when(vehicleRepository.findById(99L))
                                .thenReturn(Optional.empty());

                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "registration.pdf",
                                "application/pdf",
                                "test".getBytes());

                assertThrows(
                                RuntimeException.class,
                                () -> documentService.uploadDocument(
                                                99L, file, DocumentType.REGISTRATION, null, null));

                verify(storageService, never()).uploadFile(any());
                verify(documentRepository, never()).save(any());
        }

        @Test
        void uploadDocumentShouldRejectArchivedVehicle() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 2L);
                vehicle.setArchivedAt(Instant.now());

                when(vehicleRepository.findById(2L))
                                .thenReturn(Optional.of(vehicle));

                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "insurance.pdf",
                                "application/pdf",
                                "test".getBytes());

                assertThrows(
                                RuntimeException.class,
                                () -> documentService.uploadDocument(
                                                2L, file, DocumentType.INSURANCE, null, null));

                verify(storageService, never()).uploadFile(any());
                verify(documentRepository, never()).save(any());
        }

        @Test
        void uploadDocumentShouldRejectInvalidDates() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 3L);

                when(vehicleRepository.findById(3L))
                                .thenReturn(Optional.of(vehicle));

                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "tax-token.pdf",
                                "application/pdf",
                                "test".getBytes());

                LocalDate issueDate = LocalDate.of(2026, 5, 1);
                LocalDate expiryDate = LocalDate.of(2026, 4, 1);

                assertThrows(
                                RuntimeException.class,
                                () -> documentService.uploadDocument(
                                                3L,
                                                file,
                                                DocumentType.TAX_TOKEN,
                                                issueDate,
                                                expiryDate));

                verify(storageService, never()).uploadFile(any());
                verify(documentRepository, never()).save(any());
        }

        @Test
        void getVehicleDocumentsShouldReturnExpiryStatus() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 4L);

                VehicleDocument document = new VehicleDocument();
                document.setVehicle(vehicle);
                document.setDocumentType(DocumentType.INSURANCE);
                document.setFileName("insurance.pdf");
                document.setFileUrl("https://cloudinary.com/insurance.pdf");
                document.setPublicId("vms/insurance");
                document.setResourceType("raw");
                document.setExpiryDate(LocalDate.now().plusDays(10));

                when(vehicleRepository.existsById(4L)).thenReturn(true);
                when(documentRepository.findByVehicleId(4L))
                                .thenReturn(List.of(document));

                List<VehicleDocumentResponse> responses = documentService.getVehicleDocuments(4L);

                assertEquals(1, responses.size());
                assertEquals(DocumentType.INSURANCE, responses.get(0).documentType());
                assertEquals("EXPIRING_SOON", responses.get(0).expiryStatus());
        }

        @Test
        void deleteDocumentShouldCreateDeletionTaskAndDeleteDatabaseRecord() {

                VehicleDocument document = new VehicleDocument();
                document.setPublicId("vms/vehicle-documents/document");
                document.setResourceType("raw");

                when(documentRepository.findById(10L))
                                .thenReturn(Optional.of(document));

                documentService.deleteDocument(10L);

                verify(deletionTaskRepository).save(
                                argThat(task -> task.getPublicId().equals(
                                                "vms/vehicle-documents/document")
                                                && task.getResourceType().equals("raw")));

                verify(documentRepository).delete(document);

                verify(storageService, never()).deleteFile(any(), any());
        }

        @Test
        void uploadDocumentShouldDeleteCloudFileWhenDatabaseSaveFails() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 5L);

                when(vehicleRepository.findById(5L))
                                .thenReturn(Optional.of(vehicle));

                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "registration.pdf",
                                "application/pdf",
                                "test".getBytes());

                CloudinaryStorageService.StoredFile storedFile = new CloudinaryStorageService.StoredFile(
                                "https://cloudinary.com/document.pdf",
                                "vms/document",
                                "raw");

                when(storageService.uploadFile(file)).thenReturn(storedFile);

                when(documentRepository.save(any(VehicleDocument.class)))
                                .thenThrow(new RuntimeException("Database failure"));

                assertThrows(
                                RuntimeException.class,
                                () -> documentService.uploadDocument(
                                                5L, file, DocumentType.REGISTRATION, null, null));

                verify(storageService).uploadFile(file);
                verify(storageService).deleteFile("vms/document", "raw");
        }

        @Test
        void deleteDocumentShouldRejectUnknownDocument() {

                when(documentRepository.findById(20L))
                                .thenReturn(Optional.empty());

                assertThrows(
                                RuntimeException.class,
                                () -> documentService.deleteDocument(20L));

                verify(deletionTaskRepository, never()).save(any());
                verify(documentRepository, never()).delete(any());
                verify(storageService, never()).deleteFile(any(), any());
        }

        @Test
        void getVehicleDocumentsShouldReturnExpiredStatus() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 6L);

                VehicleDocument document = new VehicleDocument();
                document.setVehicle(vehicle);
                document.setDocumentType(DocumentType.REGISTRATION);
                document.setFileName("expired-registration.pdf");
                document.setFileUrl("https://cloudinary.com/expired.pdf");
                document.setPublicId("vms/expired");
                document.setResourceType("raw");
                document.setExpiryDate(LocalDate.now().minusDays(1));

                when(vehicleRepository.existsById(6L)).thenReturn(true);
                when(documentRepository.findByVehicleId(6L))
                                .thenReturn(List.of(document));

                List<VehicleDocumentResponse> responses = documentService.getVehicleDocuments(6L);

                assertEquals(1, responses.size());
                assertEquals("EXPIRED", responses.get(0).expiryStatus());
        }

        @Test
        void getVehicleDocumentsShouldReturnNoExpiryStatus() {

                Vehicle vehicle = new Vehicle();
                ReflectionTestUtils.setField(vehicle, "id", 7L);

                VehicleDocument document = new VehicleDocument();
                document.setVehicle(vehicle);
                document.setDocumentType(DocumentType.OTHER);
                document.setFileName("other-document.pdf");
                document.setFileUrl("https://cloudinary.com/other.pdf");
                document.setPublicId("vms/other");
                document.setResourceType("raw");
                document.setExpiryDate(null);

                when(vehicleRepository.existsById(7L)).thenReturn(true);
                when(documentRepository.findByVehicleId(7L))
                                .thenReturn(List.of(document));

                List<VehicleDocumentResponse> responses = documentService.getVehicleDocuments(7L);

                assertEquals(1, responses.size());
                assertEquals("NO_EXPIRY", responses.get(0).expiryStatus());
        }
}

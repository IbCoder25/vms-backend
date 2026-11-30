package com.vms.backend.modules.documents.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.vms.backend.common.exception.BusinessException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CloudinaryStorageService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "jpg", "jpeg", "png");

    private final ObjectProvider<Cloudinary> cloudinaryProvider;

    public CloudinaryStorageService(
            ObjectProvider<Cloudinary> cloudinaryProvider
    ) {
        this.cloudinaryProvider = cloudinaryProvider;
    }

    public StoredFile uploadFile(MultipartFile file) {

        validateFile(file);

        Cloudinary cloudinary = cloudinaryProvider.getIfAvailable();

        if (cloudinary == null) {
            throw new BusinessException(
                    "Document storage is not configured."
            );
        }

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "resource_type", "auto",
                            "folder", "vms/vehicle-documents"
                    )
            );

            String secureUrl = String.valueOf(result.get("secure_url"));
            String publicId = String.valueOf(result.get("public_id"));
            String resourceType = String.valueOf(result.get("resource_type"));

            if (secureUrl.equals("null")
                    || publicId.equals("null")
                    || resourceType.equals("null")) {
                throw new BusinessException(
                        "Cloudinary returned incomplete upload information."
                );
            }

            return new StoredFile(
                    secureUrl,
                    publicId,
                    resourceType
            );

        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(
                    "Unable to upload document to cloud storage.",
                    exception
            );
        }
    }

    public void deleteFile(String publicId, String resourceType) {

        if (publicId == null || publicId.isBlank()
                || resourceType == null || resourceType.isBlank()) {
            throw new BusinessException(
                    "Document storage information is invalid."
            );
        }

        Cloudinary cloudinary = cloudinaryProvider.getIfAvailable();

        if (cloudinary == null) {
            throw new BusinessException(
                    "Document storage is not configured."
            );
        }

        try {
            cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap("resource_type", resourceType)
            );
        } catch (Exception exception) {
            throw new BusinessException(
                    "Unable to delete document from cloud storage.",
                    exception
            );
        }
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new BusinessException(
                    "Please select a document to upload."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(
                    "Document size must not exceed 10 MB."
            );
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BusinessException(
                    "Document filename is required."
            );
        }

        int extensionIndex = originalFilename.lastIndexOf('.');

        if (extensionIndex < 0) {
            throw new BusinessException(
                    "Only PDF, JPG, JPEG and PNG files are allowed."
            );
        }

        String extension = originalFilename
                .substring(extensionIndex + 1)
                .toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(
                    "Only PDF, JPG, JPEG and PNG files are allowed."
            );
        }
    }

    public record StoredFile(
            String secureUrl,
            String publicId,
            String resourceType
    ) {
    }
}
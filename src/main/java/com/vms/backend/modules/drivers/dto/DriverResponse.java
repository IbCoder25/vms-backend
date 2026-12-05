package com.vms.backend.modules.drivers.dto;

import java.time.Instant;

public class DriverResponse {

    private Long id;
    private String fullName;
    private String licenseNumber;
    private String phoneNumber;
    private String email;
    private String address;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;

    public DriverResponse() {
    }

    public DriverResponse(Long id, String fullName, String licenseNumber,
                          String phoneNumber, String email, String address,
                          String status, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.fullName = fullName;
        this.licenseNumber = licenseNumber;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getLicenseNumber() { return licenseNumber; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

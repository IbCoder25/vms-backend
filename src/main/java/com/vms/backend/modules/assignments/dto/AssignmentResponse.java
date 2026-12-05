package com.vms.backend.modules.assignments.dto;

import java.time.Instant;

public class AssignmentResponse {

    private Long id;

    private Long driverId;
    private String driverName;
    private String licenseNumber;

    private Long vehicleId;
    private String vehicleNumber;

    private Instant assignedAt;
    private Instant releasedAt;
    private String notes;

    public AssignmentResponse(
            Long id,
            Long driverId,
            String driverName,
            String licenseNumber,
            Long vehicleId,
            String vehicleNumber,
            Instant assignedAt,
            Instant releasedAt,
            String notes) {

        this.id = id;
        this.driverId = driverId;
        this.driverName = driverName;
        this.licenseNumber = licenseNumber;
        this.vehicleId = vehicleId;
        this.vehicleNumber = vehicleNumber;
        this.assignedAt = assignedAt;
        this.releasedAt = releasedAt;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Long getDriverId() {
        return driverId;
    }

    public String getDriverName() {
        return driverName;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }

    public String getNotes() {
        return notes;
    }

    public boolean isActive() {
        return releasedAt == null;
    }
}
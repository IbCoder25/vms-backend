package com.vms.backend.modules.dashboard.dto;

import java.time.Instant;

public record DashboardResponse(
        Instant generatedAt,
        VehicleStatistics vehicles,
        DocumentStatistics documents,
        MaintenanceStatistics maintenance,
        DriverStatistics drivers,
        long activeAssignments
) {}
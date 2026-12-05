package com.vms.backend.modules.dashboard.dto;

import java.math.BigDecimal;

public record MaintenanceStatistics(
        long totalRecords,
        BigDecimal totalCost
) {}
package com.vms.backend.modules.maintenance.dto;

import java.math.BigDecimal;

public record MaintenanceSummary(
        long totalRecords,
        BigDecimal totalCost
) {}
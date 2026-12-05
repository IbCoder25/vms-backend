package com.vms.backend.modules.dashboard.dto;

public record DriverStatistics(
        long total,
        long active,
        long inactive,
        long assigned
) {}
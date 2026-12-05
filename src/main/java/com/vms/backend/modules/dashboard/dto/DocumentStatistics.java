package com.vms.backend.modules.dashboard.dto;

public record DocumentStatistics(
        long total,
        long expired,
        long expiringSoon,
        long valid,
        long noExpiryDate
) {}
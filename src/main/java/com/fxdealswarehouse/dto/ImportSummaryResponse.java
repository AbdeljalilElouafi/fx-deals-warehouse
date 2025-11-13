package com.fxdealswarehouse.dto;

import java.util.List;

public record ImportSummaryResponse(
        long imported,
        long skipped,
        List<DealError> errors
) {
    public record DealError(String dealUniqueId, String reason) {}
}
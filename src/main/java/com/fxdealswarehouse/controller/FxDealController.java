package com.fxdealswarehouse.controller;

import com.fxdealswarehouse.dto.FxDealRequest;
import com.fxdealswarehouse.dto.ImportSummaryResponse;
import com.fxdealswarehouse.service.FxDealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/deals")
@RequiredArgsConstructor
@Tag(name = "FX Deal Importer", description = "API for importing FX deals")
public class FxDealController {

    private final FxDealService fxDealService;

    @PostMapping("/import")
    @Operation(
            summary = "Import a batch of FX deals",
            description = "Imports a list of FX deals. Each deal is processed individually. " +
                    "Validation errors or duplicates will not stop other valid deals from being imported.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Import processed successfully (with or without errors)"),
                    @ApiResponse(responseCode = "400", description = "Invalid request format (e.g., bad JSON)")
            }
    )
    public ResponseEntity<ImportSummaryResponse> importDeals(@RequestBody List<FxDealRequest> dealRequests) {
        // I don't use @Valid here as I need to validate each item individually in the service
        ImportSummaryResponse summary = fxDealService.importDeals(dealRequests);
        return ResponseEntity.ok(summary);
    }
}
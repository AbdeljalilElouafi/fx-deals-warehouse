package com.fxdealswarehouse.service;

import com.fxdealswarehouse.dto.FxDealRequest;
import com.fxdealswarehouse.dto.ImportSummaryResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FxDealService {

    private final FxDealTransactionService transactionService;
    private final Validator validator;


    public ImportSummaryResponse importDeals(List<FxDealRequest> dealRequests) {
        long importedCount = 0;
        List<ImportSummaryResponse.DealError> errors = new ArrayList<>();

        for (FxDealRequest request : dealRequests) {

            Set<ConstraintViolation<FxDealRequest>> violations = validator.validate(request);
            if (!violations.isEmpty()) {
                String errorMsg = violations.stream()
                        .map(ConstraintViolation::getMessage)
                        .collect(Collectors.joining(", "));
                errors.add(new ImportSummaryResponse.DealError(request.dealUniqueId(), errorMsg));
                log.warn("Validation failed for deal {}: {}", request.dealUniqueId(), errorMsg);
                continue; // skip to the next deal
            }


            try {
                transactionService.saveDeal(request);
                importedCount++;
                log.debug("Successfully imported deal {}", request.dealUniqueId());
            } catch (DataIntegrityViolationException e) {

                String reason = "Duplicate entry for dealUniqueId";
                errors.add(new ImportSummaryResponse.DealError(request.dealUniqueId(), reason));
                log.warn("Failed to import deal {}: {}", request.dealUniqueId(), reason, e);
            } catch (Exception e) {

                String reason = "An unexpected error occurred: " + e.getMessage();
                errors.add(new ImportSummaryResponse.DealError(request.dealUniqueId(), reason));
                log.error("Failed to import deal {} with unexpected error", request.dealUniqueId(), e);
            }
        }

        return new ImportSummaryResponse(importedCount, errors.size(), errors);
    }
}
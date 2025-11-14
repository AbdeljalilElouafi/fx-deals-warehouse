package com.fxdealswarehouse.service;

import com.fxdealswarehouse.dto.FxDealRequest;
import com.fxdealswarehouse.dto.ImportSummaryResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FxDealServiceTest {

    @Mock
    private FxDealTransactionService transactionService;
    @Mock
    private Validator validator;
    @Mock
    private ConstraintViolation<FxDealRequest> violation;

    @InjectMocks
    private FxDealService fxDealService;

    private FxDealRequest validDeal1;
    private FxDealRequest validDeal2;
    private FxDealRequest invalidDeal;

    @BeforeEach
    void setUp() {
        validDeal1 = new FxDealRequest("FX123", "USD", "JPY", Instant.now(), BigDecimal.valueOf(1000));
        validDeal2 = new FxDealRequest("FX124", "EUR", "USD", Instant.now(), BigDecimal.valueOf(2000));
        invalidDeal = new FxDealRequest("", "USD", "JPY", Instant.now(), BigDecimal.ZERO);
    }

    @Test
    void testImport_AllValid() {
        when(validator.validate(any(FxDealRequest.class))).thenReturn(Set.of());

        ImportSummaryResponse summary = fxDealService.importDeals(List.of(validDeal1, validDeal2));

        assertThat(summary.imported()).isEqualTo(2);
        assertThat(summary.skipped()).isEqualTo(0);
        assertThat(summary.errors()).isEmpty();
        verify(transactionService, times(2)).saveDeal(any(FxDealRequest.class));
    }

    @Test
    void testImport_PartialImport_WithValidationError() {
        when(validator.validate(validDeal1)).thenReturn(Set.of());
        when(validator.validate(invalidDeal)).thenReturn(Set.of(violation)); // Mock a violation
        when(violation.getMessage()).thenReturn("Deal Unique ID is required");

        ImportSummaryResponse summary = fxDealService.importDeals(List.of(validDeal1, invalidDeal));

        assertThat(summary.imported()).isEqualTo(1);
        assertThat(summary.skipped()).isEqualTo(1);
        assertThat(summary.errors()).hasSize(1);
        assertThat(summary.errors().get(0).reason()).isEqualTo("Deal Unique ID is required");
        verify(transactionService, times(1)).saveDeal(validDeal1);
        verify(transactionService, never()).saveDeal(invalidDeal);
    }

    @Test
    void testImport_PartialImport_WithDuplicateError() {
        when(validator.validate(any(FxDealRequest.class))).thenReturn(Set.of());

        // Mock a failure for the second deal (duplicate)
        doNothing().when(transactionService).saveDeal(validDeal1);
        doThrow(new DataIntegrityViolationException("Duplicate key"))
                .when(transactionService).saveDeal(validDeal2);

        ImportSummaryResponse summary = fxDealService.importDeals(List.of(validDeal1, validDeal2));

        assertThat(summary.imported()).isEqualTo(1);
        assertThat(summary.skipped()).isEqualTo(1);
        assertThat(summary.errors()).hasSize(1);
        assertThat(summary.errors().get(0).dealUniqueId()).isEqualTo("FX124");
        assertThat(summary.errors().get(0).reason()).isEqualTo("Duplicate entry for dealUniqueId");

        verify(transactionService, times(1)).saveDeal(validDeal1);
        verify(transactionService, times(1)).saveDeal(validDeal2);
    }
}
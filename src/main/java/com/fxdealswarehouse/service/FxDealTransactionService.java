package com.fxdealswarehouse.service;

import com.fxdealswarehouse.dto.FxDealRequest;
import com.fxdealswarehouse.mapper.FxDealMapper;
import com.fxdealswarehouse.model.FxDeal;
import com.fxdealswarehouse.repository.FxDealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FxDealTransactionService {

    private final FxDealRepository repository;
    private final FxDealMapper mapper;


        // saves a single FxDeal in its own new transaction
        // if this fails, only this transaction is rolled back

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveDeal(FxDealRequest dealRequest) {
        // we rely on the database's unique constraint to handle duplicates
        // this will throw a DataIntegrityViolationException if the ID already exists
        FxDeal deal = mapper.toEntity(dealRequest);
        repository.save(deal);
    }
}
package com.fxdealswarehouse.repository;

import com.fxdealswarehouse.model.FxDeal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FxDealRepository extends JpaRepository<FxDeal, Long> {
    // crud methods are extended from JpaRepository interface
}
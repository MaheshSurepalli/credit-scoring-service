package com.zbank.scoring.repository;

import com.zbank.scoring.entity.CreditScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CreditScoreRepository extends JpaRepository<CreditScore, Long> {

    Optional<CreditScore> findByApplicationId(Long applicationId);
}

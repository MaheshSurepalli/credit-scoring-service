package com.zbank.scoring.repository;

import com.zbank.scoring.entity.CreditCardApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CreditCardApplicationRepository extends JpaRepository<CreditCardApplication, Long> {

    @Query("SELECT a FROM CreditCardApplication a JOIN FETCH a.customer WHERE a.applicationId = :applicationId")
    Optional<CreditCardApplication> findByIdWithCustomer(@Param("applicationId") Long applicationId);
}

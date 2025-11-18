package com.loan.app.repositories;

import com.loan.app.entities.Repayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RepaymentRepository extends JpaRepository<Repayment, Long> {
    Optional<Repayment> findByTransactionId(String transactionId);
    boolean existsByTransactionId(String transactionId);
}


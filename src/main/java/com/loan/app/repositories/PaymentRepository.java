package com.loan.app.repositories;

import com.loan.app.entities.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    
    // Idempotency check
    boolean existsByExternalTxnId(String externalTxnId);
    
    Optional<Payment> findByExternalTxnId(String externalTxnId);
    
    // Find all payments for a loan
    @Query("SELECT p FROM Payment p WHERE p.loanAccount.loanId = :loanId ORDER BY p.paymentDate DESC")
    List<Payment> findByLoanId(@Param("loanId") String loanId);
    
    // Find payments with allocations (eager fetch)
    @Query("SELECT DISTINCT p FROM Payment p " +
           "LEFT JOIN FETCH p.allocations " +
           "WHERE p.loanAccount.loanId = :loanId " +
           "ORDER BY p.paymentDate DESC")
    List<Payment> findByLoanIdWithAllocations(@Param("loanId") String loanId);
}


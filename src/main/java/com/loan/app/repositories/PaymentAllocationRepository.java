package com.loan.app.repositories;

import com.loan.app.entities.PaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, Long> {
    
    // Find all allocations for a payment
    List<PaymentAllocation> findByPaymentIdOrderByAllocationIndexAsc(Long paymentId);
    
    // Find all allocations for an installment
    @Query("SELECT pa FROM PaymentAllocation pa " +
           "JOIN FETCH pa.payment " +
           "WHERE pa.installment.id = :installmentId " +
           "ORDER BY pa.payment.paymentDate ASC")
    List<PaymentAllocation> findByInstallmentIdWithPayment(@Param("installmentId") Long installmentId);
    
    // Find allocations for a loan (through installments)
    @Query("SELECT pa FROM PaymentAllocation pa " +
           "JOIN FETCH pa.payment p " +
           "JOIN pa.installment i " +
           "WHERE i.loanAccount.loanId = :loanId " +
           "ORDER BY i.installmentNumber, p.paymentDate")
    List<PaymentAllocation> findByLoanIdWithPayments(@Param("loanId") String loanId);
}


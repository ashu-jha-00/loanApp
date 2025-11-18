package com.loan.app.repositories;

import com.loan.app.entities.LoanAccount;
import com.loan.app.enums.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoanAccountRepository extends JpaRepository<LoanAccount, Long> {
    Optional<LoanAccount> findByLoanId(String loanId);
    List<LoanAccount> findByCustomerId(Long customerId);
    List<LoanAccount> findByStatus(LoanStatus status);
    boolean existsByLoanId(String loanId);
}


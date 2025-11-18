package com.loan.app.repositories;

import com.loan.app.entities.Installment;
import com.loan.app.enums.InstallmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InstallmentRepository extends JpaRepository<Installment, Long> {
    List<Installment> findByLoanAccountId(Long loanAccountId);
    List<Installment> findByLoanAccountIdAndStatus(Long loanAccountId, InstallmentStatus status);
    Optional<Installment> findByLoanAccountIdAndInstallmentNumber(Long loanAccountId, int installmentNumber);
    List<Installment> findByDueDateBeforeAndStatus(LocalDate date, InstallmentStatus status);
}


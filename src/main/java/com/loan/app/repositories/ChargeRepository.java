package com.loan.app.repositories;

import com.loan.app.entities.Charge;
import com.loan.app.enums.ChargeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChargeRepository extends JpaRepository<Charge, Long> {
    List<Charge> findByLoanAccountId(Long loanAccountId);
    List<Charge> findByLoanAccountIdAndType(Long loanAccountId, ChargeType type);
}


package com.loan.app.services;

import com.loan.app.entities.Installment;
import com.loan.app.entities.InterestRate;
import com.loan.app.entities.LoanAccount;
import com.loan.app.enums.InstallmentStatus;
import com.loan.app.enums.InterestType;
import com.loan.app.repositories.InstallmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ScheduleService {

    @Autowired
    private InstallmentRepository installmentRepository;

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal TWELVE = new BigDecimal("12");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /**
     * Generate EMI schedule using reducing balance method
     * Formula: EMI = [P x R x (1+R)^N] / [(1+R)^N-1]
     * where P = Principal, R = Monthly interest rate, N = Number of months
     */
    @Transactional
    public List<Installment> generateSchedule(LoanAccount loan) {
        List<Installment> schedule = new ArrayList<>();

        BigDecimal principal = loan.getPrincipal();
        int tenure = loan.getTenureMonths();
        InterestRate interestRateEntity = loan.getInterestRate();
        LocalDate startDate = loan.getStartDate();

        BigDecimal monthlyRate = interestRateEntity.getBaseRate()
                .divide(TWELVE, 10, ROUNDING)
                .divide(HUNDRED, 10, ROUNDING);
        BigDecimal emi = calculateEMI(principal, monthlyRate, tenure);

        BigDecimal remainingPrincipal = principal;

        for (int i = 1; i <= tenure; i++) {
            LocalDate dueDate = startDate.plusMonths(i);

            // Check if there's a stepped rate for this installment
            BigDecimal currentRate = getApplicableRate(interestRateEntity, i);
            monthlyRate = currentRate.divide(TWELVE, 10, ROUNDING)
                    .divide(HUNDRED, 10, ROUNDING);

            // For stepped rates, recalculate EMI
            if (interestRateEntity.getType() == InterestType.STEP &&
                    interestRateEntity.getSteppedRates().containsKey(i)) {
                int remainingTenure = tenure - i + 1;
                emi = calculateEMI(remainingPrincipal, monthlyRate, remainingTenure);
            }

            BigDecimal interestComponent = remainingPrincipal
                    .multiply(monthlyRate)
                    .setScale(SCALE, ROUNDING);
            BigDecimal principalComponent = emi.subtract(interestComponent)
                    .setScale(SCALE, ROUNDING);

            // For last installment, adjust to account for rounding errors
            if (i == tenure) {
                principalComponent = remainingPrincipal.setScale(SCALE, ROUNDING);
                emi = principalComponent.add(interestComponent)
                        .setScale(SCALE, ROUNDING);
            }

            Installment installment = new Installment(
                    i,
                    dueDate,
                    principalComponent,
                    interestComponent,
                    emi
            );

            schedule.add(installment);
            remainingPrincipal = remainingPrincipal.subtract(principalComponent);
        }

        return schedule;
    }

    /**
     * Update schedule after interest rate change
     * Only future installments are recalculated
     */
    @Transactional
    public void updateScheduleAfterRateChange(LoanAccount loan, BigDecimal newRate, int effectiveFromInstallment) {
        List<Installment> allInstallments = loan.getSchedule();

        // Calculate remaining principal at the point of rate change
        BigDecimal remainingPrincipal = BigDecimal.ZERO;
        for (Installment inst : allInstallments) {
            if (inst.getInstallmentNumber() < effectiveFromInstallment) {
                if (inst.getStatus() == InstallmentStatus.DUE || inst.getStatus() == InstallmentStatus.LATE) {
                    remainingPrincipal = remainingPrincipal.add(inst.getPrincipalComponent());
                }
            } else {
                remainingPrincipal = remainingPrincipal.add(inst.getPrincipalComponent());
            }
        }

        int remainingTenure = loan.getTenureMonths() - effectiveFromInstallment + 1;
        BigDecimal monthlyRate = newRate.divide(TWELVE, 10, ROUNDING)
                .divide(HUNDRED, 10, ROUNDING);
        BigDecimal newEMI = calculateEMI(remainingPrincipal, monthlyRate, remainingTenure);

        // Update future installments
        for (Installment installment : allInstallments) {
            if (installment.getInstallmentNumber() >= effectiveFromInstallment) {
                BigDecimal interestComponent = remainingPrincipal
                        .multiply(monthlyRate)
                        .setScale(SCALE, ROUNDING);
                BigDecimal principalComponent = newEMI.subtract(interestComponent)
                        .setScale(SCALE, ROUNDING);

                // For last installment
                if (installment.getInstallmentNumber() == loan.getTenureMonths()) {
                    principalComponent = remainingPrincipal.setScale(SCALE, ROUNDING);
                    newEMI = principalComponent.add(interestComponent)
                            .setScale(SCALE, ROUNDING);
                }

                installment.setPrincipalComponent(principalComponent);
                installment.setInterestComponent(interestComponent);
                installment.setTotalAmount(newEMI);
                installment.setBalanceRemaining(newEMI);

                remainingPrincipal = remainingPrincipal.subtract(principalComponent);
                installmentRepository.save(installment);
            }
        }
    }

    /**
     * Calculate EMI using the standard formula
     */
    private BigDecimal calculateEMI(BigDecimal principal, BigDecimal monthlyRate, int tenure) {
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(new BigDecimal(tenure), SCALE, ROUNDING);
        }

        // EMI = [P x R x (1+R)^N] / [(1+R)^N-1]
        BigDecimal onePlusRate = BigDecimal.ONE.add(monthlyRate);
        BigDecimal power = onePlusRate.pow(tenure);

        BigDecimal numerator = principal.multiply(monthlyRate).multiply(power);
        BigDecimal denominator = power.subtract(BigDecimal.ONE);

        return numerator.divide(denominator, SCALE, ROUNDING);
    }

    /**
     * Get applicable interest rate for a given installment number
     * Handles stepped interest rates
     */
    private BigDecimal getApplicableRate(InterestRate interestRate, int installmentNumber) {
        if (interestRate.getType() != InterestType.STEP) {
            return interestRate.getBaseRate();
        }

        Map<Integer, BigDecimal> steppedRates = interestRate.getSteppedRates();
        if (steppedRates == null || steppedRates.isEmpty()) {
            return interestRate.getBaseRate();
        }

        // Find the applicable rate for this installment
        BigDecimal applicableRate = interestRate.getBaseRate();
        for (Map.Entry<Integer, BigDecimal> entry : steppedRates.entrySet()) {
            if (installmentNumber >= entry.getKey()) {
                applicableRate = entry.getValue();
            }
        }

        return applicableRate;
    }
}
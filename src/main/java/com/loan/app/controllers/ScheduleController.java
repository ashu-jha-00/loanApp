package com.loan.app.controllers;

import com.loan.app.dto.InstallmentDTO;
import com.loan.app.dto.RateChangeRequest;
import com.loan.app.dto.RateChangeResponse;
import com.loan.app.dto.ScheduleResponse;
import com.loan.app.entities.Installment;
import com.loan.app.entities.LoanAccount;
import com.loan.app.services.LoanService;
import com.loan.app.services.ScheduleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/loans/{loanId}/schedule")
public class ScheduleController {

    @Autowired
    private LoanService loanService;

    @Autowired
    private ScheduleService scheduleService;

    /**
     * GET /loans/{loanId}/schedule
     * Get loan repayment schedule
     */
    @GetMapping
    public ResponseEntity<ScheduleResponse> getSchedule(@PathVariable String loanId) {
        LoanAccount loan = loanService.getLoanByLoanId(loanId);
        
        List<InstallmentDTO> installments = loan.getSchedule().stream()
                .sorted(Comparator.comparing(Installment::getInstallmentNumber))
                .map(inst -> new InstallmentDTO(
                    inst.getInstallmentNumber(),
                    inst.getDueDate(),
                    inst.getPrincipalComponent(),
                    inst.getInterestComponent(),
                    inst.getTotalAmount(),
                    inst.getStatus().name()
                ))
                .collect(Collectors.toList());

        ScheduleResponse response = new ScheduleResponse(loan.getLoanId(), installments);
        return ResponseEntity.ok(response);
    }

    /**
     * PUT /loans/{loanId}/schedule/rate-change
     * Update schedule after interest rate change
     */
    @PutMapping("/rate-change")
    public ResponseEntity<RateChangeResponse> updateScheduleAfterRateChange(
            @PathVariable String loanId,
            @Valid @RequestBody RateChangeRequest request) {
        
        LoanAccount loan = loanService.getLoanByLoanId(loanId);
        
        scheduleService.updateScheduleAfterRateChange(
            loan,
            request.getNewInterestRate(),
            request.getEffectiveFromInstallment()
        );

        RateChangeResponse response = new RateChangeResponse(
            "Schedule updated successfully",
            request.getEffectiveFromInstallment()
        );

        return ResponseEntity.ok(response);
    }
}


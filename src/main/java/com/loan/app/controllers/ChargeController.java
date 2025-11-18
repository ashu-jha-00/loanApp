package com.loan.app.controllers;

import com.loan.app.dto.ChargeRequest;
import com.loan.app.dto.ChargeResponse;
import com.loan.app.entities.Charge;
import com.loan.app.entities.LoanAccount;
import com.loan.app.services.ChargeService;
import com.loan.app.services.LoanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/loans/{loanId}/charges")
public class ChargeController {

    @Autowired
    private LoanService loanService;

    @Autowired
    private ChargeService chargeService;

    /**
     * POST /loans/{loanId}/charges/late-fee
     * Apply late fee to an installment
     */
    @PostMapping("/late-fee")
    public ResponseEntity<ChargeResponse> applyLateFee(
            @PathVariable String loanId,
            @Valid @RequestBody ChargeRequest request) {
        
        LoanAccount loan = loanService.getLoanByLoanId(loanId);
        Charge charge = chargeService.applyLateFees(loan, request.getInstallmentNumber());

        ChargeResponse response = new ChargeResponse(
            "Late fee applied to installment " + request.getInstallmentNumber(),
            charge.getAmount()
        );

        return ResponseEntity.ok(response);
    }

    /**
     * POST /loans/{loanId}/charges/foreclosure
     * Apply foreclosure charge
     */
    @PostMapping("/foreclosure")
    public ResponseEntity<ChargeResponse> applyForeclosureCharge(
            @PathVariable String loanId,
            @Valid @RequestBody ChargeRequest request) {
        
        LoanAccount loan = loanService.getLoanByLoanId(loanId);
        Charge charge = chargeService.applyForeclosureCharge(loan, request.getForeclosureDate());

        ChargeResponse response = new ChargeResponse(
            "Foreclosure charge applied",
            charge.getAmount()
        );

        return ResponseEntity.ok(response);
    }
}


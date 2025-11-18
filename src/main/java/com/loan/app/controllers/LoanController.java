package com.loan.app.controllers;

import com.loan.app.dto.*;
import com.loan.app.entities.LoanAccount;
import com.loan.app.services.LoanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/loans")
public class LoanController {

    @Autowired
    private LoanService loanService;

    /**
     * POST /loans
     * Create a new loan
     */
    @PostMapping
    public ResponseEntity<CreateLoanResponse> createLoan(@Valid @RequestBody CreateLoanRequest request) {
        LoanAccount loan = loanService.createLoan(
            request.getCustomerId(),
            request.getPrincipal(),
            request.getInterestRate(),
            request.getInterestType(),
            request.getTenureMonths()
        );

        CreateLoanResponse response = new CreateLoanResponse(
            loan.getLoanId(),
            "Loan created successfully",
            loan.getStatus().name()
        );

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * POST /loans/{loanId}/foreclose
     * Foreclose a loan
     */
    @PostMapping("/{loanId}/foreclose")
    public ResponseEntity<ForecloseLoanResponse> forecloseLoan(
            @PathVariable String loanId,
            @Valid @RequestBody ForecloseLoanRequest request) {
        
        var foreclosureAmount = loanService.forecloseLoan(loanId, request.getForeclosureDate());

        ForecloseLoanResponse response = new ForecloseLoanResponse(
            "Loan foreclosed successfully",
            foreclosureAmount,
            "FORECLOSED"
        );

        return ResponseEntity.ok(response);
    }

    /**
     * GET /loans/{loanId}
     * Get loan details
     */
    @GetMapping("/{loanId}")
    public ResponseEntity<LoanDetailsResponse> getLoanDetails(@PathVariable String loanId) {
        LoanDetailsResponse loan = loanService.getLoanDetails(loanId);
        return ResponseEntity.ok(loan);
    }
}


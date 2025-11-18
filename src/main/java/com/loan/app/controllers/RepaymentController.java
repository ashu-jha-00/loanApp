package com.loan.app.controllers;

import com.loan.app.dto.RepaymentRequest;
import com.loan.app.dto.RepaymentResponse;
import com.loan.app.entities.Installment;
import com.loan.app.entities.LoanAccount;
import com.loan.app.entities.Payment;
import com.loan.app.entities.PaymentAllocation;
import com.loan.app.entities.Repayment;
import com.loan.app.exceptions.ResourceNotFoundException;
import com.loan.app.services.LoanService;
import com.loan.app.services.RepaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/loans/{loanId}/repayments")
public class RepaymentController {

    @Autowired
    private LoanService loanService;

    @Autowired
    private RepaymentService repaymentService;

    /**
     * POST /loans/{loanId}/repayments
     * Apply a repayment to a loan
     */
    @PostMapping
    public ResponseEntity<RepaymentResponse> applyRepayment(
            @PathVariable String loanId,
            @Valid @RequestBody RepaymentRequest request) {
        
        LoanAccount loan = loanService.getLoanByLoanId(loanId);

        // Create Repayment entity from request
        Repayment repayment = new Repayment(
            request.getAmountPaid(),
            request.getPaymentDate(),
            request.getMode(),
            request.getTransactionId()
        );

        Payment payment = repaymentService.applyRepayment(loan, repayment);

        // Get the last affected installment for response
        Installment lastInstallment = payment.getAllocations().isEmpty() ? null :
            payment.getAllocations().get(payment.getAllocations().size() - 1).getInstallment();

        RepaymentResponse response = new RepaymentResponse(
            lastInstallment != null ? lastInstallment.getInstallmentNumber() : 0,
            lastInstallment != null ? lastInstallment.getStatus().name() : "UNKNOWN",
            "Repayment applied successfully"
        );

        return ResponseEntity.ok(response);
    }

    /**
     * GET /loans/{loanId}/repayments
     * Get repayment history for a loan
     */

    @GetMapping
    public ResponseEntity<Map<String, Object>> getRepaymentHistory(@PathVariable String loanId) {
        LoanAccount loan = loanService.getLoanByLoanId(loanId);

        // NEW: Read from PaymentAllocations if available, fallback to Repayments
        List<Map<String, Object>> repaymentList = loan.getSchedule().stream()
                .flatMap(inst -> {
                    // Try new allocations first
                    if (!inst.getPaymentAllocations().isEmpty()) {
                        return inst.getPaymentAllocations().stream()
                                .map(alloc -> buildResponseFromAllocation(inst, alloc));
                    } else {
                        // Fallback to old repayments
                        return inst.getRepayments().stream()
                                .map(rep -> buildResponseFromRepayment(inst, rep));
                    }
                })
                // Sort by installment number FIRST, then by payment date
                .sorted(Comparator
                        .comparing((Map<String, Object> m) -> (Integer) m.get("installmentNumber"))
                        .thenComparing(m -> (LocalDate) m.get("paymentDate")))
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("loanId", loan.getLoanId());
        response.put("totalRepayments", repaymentList.size());
        response.put("repayments", repaymentList);

        return ResponseEntity.ok(response);
    }

    // NEW: Build response from PaymentAllocation
    private Map<String, Object> buildResponseFromAllocation(Installment inst, PaymentAllocation alloc) {
        Map<String, Object> map = new HashMap<>();
        map.put("transactionId", alloc.getPayment().getExternalTxnId());
        map.put("installmentNumber", inst.getInstallmentNumber());
        map.put("amountPaid", alloc.getAmountApplied());
        map.put("paymentDate", alloc.getPayment().getPaymentDate());
        map.put("mode", alloc.getPayment().getMode());
        map.put("installmentStatus", inst.getStatus().name());
        map.put("balanceRemaining", inst.getBalanceRemaining());
        map.put("balanceAfterPayment", alloc.getBalanceAfterInstallment());
        return map;
    }

    // EXISTING: Build response from Repayment (backward compatibility)
    private Map<String, Object> buildResponseFromRepayment(Installment inst, Repayment rep) {
        Map<String, Object> map = new HashMap<>();
        map.put("transactionId", rep.getTransactionId());
        map.put("installmentNumber", inst.getInstallmentNumber());
        map.put("amountPaid", rep.getAmount());
        map.put("paymentDate", rep.getPaymentDate());
        map.put("mode", rep.getMode());
        map.put("installmentStatus", inst.getStatus().name());
        map.put("balanceRemaining", inst.getBalanceRemaining());
        map.put("balanceAfterPayment", rep.getBalanceAfterPayment());
        return map;
    }

    @GetMapping("/installment/{installmentNumber}")
    public ResponseEntity<Map<String, Object>> getInstallmentRepayments(
            @PathVariable String loanId,
            @PathVariable int installmentNumber) {

        LoanAccount loan = loanService.getLoanByLoanId(loanId);

        Installment installment = loan.getSchedule().stream()
                .filter(inst -> inst.getInstallmentNumber() == installmentNumber)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Installment not found"));

        List<Map<String, Object>> payments = installment.getRepayments().stream()
                .map(repayment -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("transactionId", repayment.getTransactionId());
                    map.put("amount", repayment.getAmount());
                    map.put("paymentDate", repayment.getPaymentDate());
                    map.put("mode", repayment.getMode());
                    
                    // Add historical balance after this payment
                    map.put("balanceAfterPayment", repayment.getBalanceAfterPayment());
                    
                    return map;
                })
                // Sort by payment date
                .sorted(Comparator.comparing(m -> (LocalDate) m.get("paymentDate")))
                .collect(Collectors.toList());

        var totalPaid = installment.getTotalPaid();

        Map<String, Object> response = new HashMap<>();
        response.put("installmentNumber", installmentNumber);
        response.put("totalAmount", installment.getTotalAmount());
        response.put("totalPaid", totalPaid);
        
        // Renamed for clarity: current balance vs historical
        response.put("currentBalance", installment.getBalanceRemaining());
        
        response.put("status", installment.getStatus().name());
        response.put("payments", payments);
        response.put("paymentCount", payments.size());

        return ResponseEntity.ok(response);
    }
}


package com.loan.app.controllers;

import com.loan.app.entities.Payment;
import com.loan.app.repositories.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/loans/{loanId}/payments")
public class PaymentController {

    @Autowired
    private PaymentRepository paymentRepository;

    /**
     * NEW ENDPOINT: Get payment-centric view (one row per payment)
     * GET /loans/{loanId}/payments
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getPayments(@PathVariable String loanId) {
        List<Payment> payments = paymentRepository.findByLoanIdWithAllocations(loanId);
        
        List<Map<String, Object>> paymentList = payments.stream()
            .map(payment -> {
                Map<String, Object> map = new HashMap<>();
                map.put("paymentId", payment.getId());
                map.put("transactionId", payment.getExternalTxnId());
                map.put("totalAmount", payment.getAmountTotal());
                map.put("paymentDate", payment.getPaymentDate());
                map.put("mode", payment.getMode());
                map.put("createdAt", payment.getCreatedAt());
                map.put("allocations", payment.getAllocations().stream()
                    .map(alloc -> Map.of(
                        "installmentNumber", alloc.getInstallment().getInstallmentNumber(),
                        "amountApplied", alloc.getAmountApplied(),
                        "balanceAfter", alloc.getBalanceAfterInstallment()
                    ))
                    .collect(Collectors.toList())
                );
                return map;
            })
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(Map.of(
            "loanId", loanId,
            "totalPayments", paymentList.size(),
            "payments", paymentList
        ));
    }
}


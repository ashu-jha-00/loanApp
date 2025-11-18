# Ledger Architecture Migration Guide

## 🎯 Overview

This document details the migration from a simple repayment model to a banking-grade ledger-style payment architecture.

---

## ⚠️ Problem Statement

### The Bug
When a single payment (e.g., ₹200) covered multiple installments (e.g., ₹171.56 + ₹28.44), the system had:
- ❌ ONE `Repayment` record trying to represent TWO installment portions
- ❌ `balanceAfterPayment` field getting overwritten
- ❌ Loss of historical balance data
- ❌ Incorrect balance display in repayment history

### Example of the Issue
```
Payment: ₹200
Installment 1: ₹171.56 due → Fully paid → balance: 0.00
Installment 2: ₹171.56 due → ₹28.44 paid → balance: 143.12

Old System:
- Created ONE Repayment record
- balanceAfterPayment = 0.56 (WRONG! Should be 143.12)
- History lost when next payment arrived
```

---

## ✅ Solution: Ledger-Style Architecture

### Core Concept
Separate "payment received" from "payment allocation":
- **Payment**: ONE record per client transaction (parent)
- **PaymentAllocation**: N records showing distribution to installments (children)

### Entity Design

#### Payment (Parent)
```java
@Entity
@Table(name = "payments")
public class Payment {
    Long id;
    String externalTxnId;      // ← Idempotency key
    LoanAccount loanAccount;
    BigDecimal amountTotal;    // ← Total received
    LocalDate paymentDate;
    String mode;
    LocalDateTime createdAt;
    List<PaymentAllocation> allocations;  // ← Children
}
```

#### PaymentAllocation (Child)
```java
@Entity
@Table(name = "payment_allocations")
public class PaymentAllocation {
    Long id;
    Payment payment;                      // ← Link to parent
    Installment installment;              // ← Which installment
    BigDecimal amountApplied;            // ← Portion for this installment
    BigDecimal balanceAfterInstallment;  // ← Historical snapshot
    Integer allocationIndex;             // ← Sequence (0, 1, 2...)
}
```

---

## 📁 Files Changed

### ✅ NEW Files (5)
1. **`entities/Payment.java`**
   - Parent entity for client payments
   - Unique constraint on `externalTxnId`
   - OneToMany relationship with `PaymentAllocation`

2. **`entities/PaymentAllocation.java`**
   - Child entity for payment distribution
   - Tracks portion applied to each installment
   - Stores historical balance snapshot

3. **`repositories/PaymentRepository.java`**
   - Methods: `existsByExternalTxnId()`, `findByLoanId()`, etc.
   - Idempotency check support

4. **`repositories/PaymentAllocationRepository.java`**
   - Methods: `findByPaymentId()`, `findByInstallmentId()`, etc.
   - Join queries with Payment

5. **`controllers/PaymentController.java`** (Optional)
   - NEW endpoint: `GET /loans/{loanId}/payments`
   - Payment-centric view of transaction history

### 🔄 MODIFIED Files (4)
1. **`entities/Installment.java`**
   - Added `List<PaymentAllocation> paymentAllocations`
   - Updated `getTotalPaid()` to prefer allocations
   - Fallback to old repayments for backward compatibility

2. **`entities/LoanAccount.java`**
   - Added `List<Payment> payments`
   - OneToMany relationship with Payment

3. **`services/RepaymentService.java`** (Major Changes)
   - **Dual-write pattern**: Writes to BOTH old and new tables
   - Creates ONE `Payment` + N `PaymentAllocation` records
   - Also creates legacy `Repayment` records (for migration)
   - Idempotency check on `Payment.externalTxnId`

4. **`controllers/RepaymentController.java`**
   - Updated `getRepaymentHistory()` to read from new tables
   - Fallback to old `Repayment` table if allocations empty
   - Helper methods: `buildResponseFromAllocation()`, `buildResponseFromRepayment()`

### ✅ UNCHANGED Files (Backward Compatible)
- `entities/Repayment.java` - Still exists, still works
- `repositories/RepaymentRepository.java` - Still functional
- All DTOs - No changes needed
- All other controllers - No changes needed

---

## 🔄 Migration Strategy (Dual-Write)

### Phase 1: Deploy (CURRENT)
```
✅ New tables: payments, payment_allocations
✅ Service: Writes to BOTH old and new tables
✅ Controller: Reads from NEW, fallbacks to OLD
✅ Zero downtime
✅ Existing data still accessible
```

### Phase 2: Backfill (Future - Optional)
```sql
-- Convert existing repayments to new format
-- For each old repayment:
--   1. Create Payment record
--   2. Create PaymentAllocation record
-- This is optional but recommended for complete audit trail
```

### Phase 3: Read-Only Old Table (Future)
```
- Stop writing to repayments table
- Keep for historical data
- All new payments use ledger architecture
```

### Phase 4: Retire (Optional, 6+ months later)
```
- Archive old repayments table
- Fully migrate to ledger
```

---

## 🚀 How It Works Now

### Example: Pay ₹200 towards loan with 2 unpaid installments

**Before (OLD SYSTEM):**
```
POST /loans/LOAN123/repayments
{
  "amountPaid": 200,
  "transactionId": "TXN123",
  "mode": "UPI",
  "paymentDate": "2025-11-11"
}

Result:
- ONE Repayment record created
- balanceAfterPayment = 143.12 (for installment 2)
- Historical balance for installment 1 = LOST ❌
```

**After (NEW SYSTEM):**
```
POST /loans/LOAN123/repayments
{
  "amountPaid": 200,
  "transactionId": "TXN123",
  "mode": "UPI",
  "paymentDate": "2025-11-11"
}

Result:
1. ONE Payment record:
   - id: 42
   - external_txn_id: "TXN123"
   - amount_total: 200.00

2. TWO PaymentAllocation records:
   - Allocation 0:
     - installment_id: 1
     - amount_applied: 171.56
     - balance_after_installment: 0.00 ✅
   
   - Allocation 1:
     - installment_id: 2
     - amount_applied: 28.44
     - balance_after_installment: 143.12 ✅

3. TWO legacy Repayment records (for backward compatibility):
   - Repayment 1: transactionId="TXN123", amount=171.56
   - Repayment 2: transactionId="TXN123-P2", amount=28.44
```

---

## 📊 API Changes

### Existing Endpoints (No breaking changes)
```
POST /loans/{loanId}/repayments
✅ Same request format
✅ Same response format
✅ Now uses ledger internally

GET /loans/{loanId}/repayments
✅ Same response format
✅ Automatically reads from new tables
✅ Falls back to old tables for historical data
```

### New Endpoint (Payment-centric view)
```
GET /loans/{loanId}/payments

Response:
{
  "loanId": "LOAN123",
  "totalPayments": 1,
  "payments": [
    {
      "paymentId": 42,
      "transactionId": "TXN123",
      "totalAmount": 200.00,
      "paymentDate": "2025-11-11",
      "mode": "UPI",
      "createdAt": "2025-11-11T10:30:00",
      "allocations": [
        {
          "installmentNumber": 1,
          "amountApplied": 171.56,
          "balanceAfter": 0.00
        },
        {
          "installmentNumber": 2,
          "amountApplied": 28.44,
          "balanceAfter": 143.12
        }
      ]
    }
  ]
}
```

---

## 🎯 Benefits

### 1. Correctness
- ✅ Every rupee accounted for
- ✅ Accurate historical balances
- ✅ No data loss

### 2. Auditability
- ✅ Complete audit trail
- ✅ Payment → Allocation → Installment chain
- ✅ Immutable ledger (append-only)

### 3. Scalability
- ✅ Easy to add: refunds, adjustments, disputes
- ✅ Support for: partial refunds, chargebacks
- ✅ Future: reconciliation, settlement flows

### 4. Industry Standard
- ✅ Banking/fintech best practice
- ✅ Accounting double-entry pattern
- ✅ Regulatory compliance ready

### 5. Backward Compatible
- ✅ Zero downtime migration
- ✅ Existing data still accessible
- ✅ Dual-write ensures safety

---

## 🧪 Testing

### Test Case 1: Single Installment Payment
```bash
POST /loans/LOAN123/repayments
{
  "amountPaid": 171.56,
  "transactionId": "TXN001",
  "mode": "UPI"
}

Expected:
- 1 Payment record
- 1 PaymentAllocation (balance: 0.00)
- Installment 1 status: PAID
```

### Test Case 2: Multi-Installment Payment
```bash
POST /loans/LOAN123/repayments
{
  "amountPaid": 200.00,
  "transactionId": "TXN002",
  "mode": "UPI"
}

Expected:
- 1 Payment record
- 2 PaymentAllocation records
- Installment 1 status: PAID (balance: 0.00)
- Installment 2 status: PARTIAL (balance: 143.12)
```

### Test Case 3: Idempotency
```bash
# First request
POST /loans/LOAN123/repayments {"transactionId": "TXN003", ...}
Response: 200 OK

# Duplicate request
POST /loans/LOAN123/repayments {"transactionId": "TXN003", ...}
Response: 409 Conflict
```

### Test Case 4: History Retrieval
```bash
GET /loans/LOAN123/repayments

Expected:
- All payments listed by installment
- Each with accurate balanceAfterPayment
- Sorted by installment number, then payment date
```

---

## 📈 Database Schema

```sql
-- New parent table
CREATE TABLE payments (
  id BIGSERIAL PRIMARY KEY,
  external_txn_id VARCHAR(255) UNIQUE NOT NULL,  -- Idempotency
  loan_id BIGINT NOT NULL REFERENCES loan_accounts(id),
  amount_total DECIMAL(15,2) NOT NULL,
  payment_date DATE NOT NULL,
  mode VARCHAR(50) NOT NULL,
  created_at TIMESTAMP NOT NULL
);

-- New child table
CREATE TABLE payment_allocations (
  id BIGSERIAL PRIMARY KEY,
  payment_id BIGINT NOT NULL REFERENCES payments(id),
  installment_id BIGINT NOT NULL REFERENCES installments(id),
  amount_applied DECIMAL(15,2) NOT NULL,
  balance_after_installment DECIMAL(15,2) NOT NULL,
  allocation_index INTEGER NOT NULL,
  UNIQUE (payment_id, allocation_index)
);

-- Indexes for performance
CREATE INDEX idx_external_txn ON payments(external_txn_id);
CREATE INDEX idx_payment_loan_id ON payments(loan_id);
CREATE INDEX idx_payment_date ON payments(payment_date);
CREATE INDEX idx_alloc_payment_id ON payment_allocations(payment_id);
CREATE INDEX idx_alloc_installment_id ON payment_allocations(installment_id);
```

---

## ⚠️ Important Notes

1. **Dual-Write Period**: During migration, the system writes to BOTH old and new tables. This ensures zero downtime.

2. **Idempotency**: Idempotency check now happens on `Payment.externalTxnId`. The system will reject duplicate payment attempts.

3. **Backward Compatibility**: Old `Repayment` records are still created (with suffixed transaction IDs for portions). This ensures existing queries continue to work.

4. **Performance**: New indexes ensure query performance remains optimal. Join queries use `JOIN FETCH` for efficiency.

5. **Data Integrity**: Foreign key constraints and unique constraints ensure data consistency.

---

## 🎓 Learning Resources

- [Double-Entry Bookkeeping](https://en.wikipedia.org/wiki/Double-entry_bookkeeping)
- [Event Sourcing Pattern](https://martinfowler.com/eaaDev/EventSourcing.html)
- [Banking Ledger Systems](https://www.moderntreasury.com/learn/what-is-a-ledger)

---

## 🤝 Next Steps

1. ✅ Deploy code (DONE)
2. ⏳ Monitor dual-write performance
3. ⏳ (Optional) Backfill existing repayments
4. ⏳ Transition to read-only old table
5. ⏳ (Optional) Retire old table after 6+ months

---

**Migration Status**: ✅ Phase 1 Complete (Dual-Write Active)

**Last Updated**: 2025-11-11


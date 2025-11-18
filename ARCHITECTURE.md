# System Architecture - Loan Management System

## High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                          CLIENT LAYER                           │
│                    (Postman / cURL / Browser)                   │
└────────────────────────────┬────────────────────────────────────┘
                             │ HTTP/REST
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                      CONTROLLER LAYER                           │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐           │
│  │     Loan     │  │   Schedule   │  │  Repayment   │           │
│  │  Controller  │  │  Controller  │  │  Controller  │  + More   │
│  └──────────────┘  └──────────────┘  └──────────────┘           │
│         │                  │                  │                 │
│         └──────────────────┴──────────────────┘                 │
└────────────────────────────┬────────────────────────────────────┘
                             │ DTO Objects
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                       SERVICE LAYER                             │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │     Loan     │  │   Schedule   │  │  Repayment   │         │
│  │   Service    │  │   Service    │  │   Service    │  + More │
│  └──────────────┘  └──────────────┘  └──────────────┘         │
│         │                  │                  │                  │
│         └──────────────────┴──────────────────┘                 │
│              Business Logic & Orchestration                      │
└────────────────────────────┬────────────────────────────────────┘
                             │ Entities
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                     REPOSITORY LAYER                            │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │   Customer   │  │  LoanAccount │  │ Installment  │         │
│  │  Repository  │  │  Repository  │  │  Repository  │  + More │
│  └──────────────┘  └──────────────┘  └──────────────┘         │
│                 Spring Data JPA Interfaces                       │
└────────────────────────────┬────────────────────────────────────┘
                             │ SQL
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                       DATABASE LAYER                            │
│                      H2 In-Memory DB                            │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐      │
│  │Customers │  │  Loans   │  │Installmts│  │Repayments│ +More│
│  └──────────┘  └──────────┘  └──────────┘  └──────────┘      │
└─────────────────────────────────────────────────────────────────┘

                    CROSS-CUTTING CONCERNS
┌─────────────────────────────────────────────────────────────────┐
│  Exception Handling │ Validation │ Transaction Mgmt │ Logging   │
└─────────────────────────────────────────────────────────────────┘
```

---

## Entity Relationships

### Updated Architecture (Ledger Style)

```
                    ┌─────────────┐
                    │  Customer   │
                    ├─────────────┤
                    │ id (PK)     │
                    │ customerId  │
                    │ name        │
                    │ email       │
                    └──────┬──────┘
                           │
                           │ 1:N
                           │
                    ┌──────▼──────┐
                    │ LoanAccount │◄─────────────┐
                    ├─────────────┤              │
                    │ id (PK)     │              │
                    │ loanId      │              │
                    │ principal   │              │
                    │ tenure      │                │ 1:N
                    │ status      │                   │
                    │ version     │              ┌──────┴──────┐
                    └──┬──────┬───┘              │   Payment   │
                       │      │                  ├─────────────┤
              ┌────────┘      └────────┐         │ id (PK)     │
              │ 1:N              1:N   │         │ external_   │
              │                        │         │   txn_id    │◄─ UNIQUE (Idempotency)
      ┌───────▼──────┐         ┌───────▼──────┐  │ amount_total│
      │ Installment  │         │    Charge    │  │ payment_date│
      ├──────────────┤         ├──────────────┤  │ mode        │
      │ id (PK)      │         │ id (PK)      │  │ created_at  │
      │ loanId (FK)  │         │ loanId (FK)  │  └──────┬──────┘
      │ number       │         │ type         │         │
      │ dueDate      │         │ amount       │         │ 1:N
      │ principal    │         │ appliedDate  │         │
      │ interest     │         └──────────────┘  ┌──────▼───────────┐
      │ total        │                           │PaymentAllocation │
      │ status       │                           ├──────────────────┤
      │ balance      │                           │ id (PK)          │
      └──────┬───────┘                           │ payment_id (FK)  │
             │ 1:N                               │ installment_id   │
             │                                   │ amount_applied   │
             └───────────────────────────────────┤ balance_after    │
                                                 │ alloc_index      │
                                                 └──────────────────┘

      ┌──────────────┐
      │ InterestRate │
      ├──────────────┤
      │ id (PK)      │
      │ type         │
      │ baseRate     │
      │ steppedRates │ ◄── Map<Int, BigDecimal>
      └──────────────┘
             ▲
             │ 1:1
             │
         LoanAccount

**Key Improvements:**
- Payment spanning multiple installments now properly tracked
- Complete audit trail via PaymentAllocation ledger
- Idempotency at Payment level (cleaner)
- Full payment history preserved (no data loss)
- Banking industry standard design
```

---

## API Flow Examples

### Flow 1: Create Loan

```
Client
  │
  │ POST /loans
  │ { customerId, principal, tenure, rate, type }
  ▼
LoanController.createLoan()
  │
  │ Validate request
  ▼
LoanService.createLoan()
  │
  ├─► CustomerRepository.findByCustomerId()
  │   └─► Validate customer exists
  │
  ├─► Create InterestRate entity
  │
  ├─► Create LoanAccount entity
  │
  ├─► ScheduleService.generateSchedule()
  │   │
  │   ├─► Calculate EMI
  │   │   Formula: [P×R×(1+R)^N] / [(1+R)^N-1]
  │   │
  │   ├─► For each month (1 to N):
  │   │   ├─► Calculate interest component
  │   │   ├─► Calculate principal component
  │   │   └─► Create Installment entity
  │   │
  │   └─► Return List<Installment>
  │
  ├─► Add installments to loan
  │
  ├─► LoanAccountRepository.save()
  │
  └─► Return CreateLoanResponse
      │
      ▼
    Client
```

---

### Flow 2: Apply Repayment (with Ledger Architecture & Idempotency)

```
Client
  │
  │ POST /loans/{loanId}/repayments
  │ { amount, date, mode, transactionId }
  ▼
RepaymentController.applyRepayment()
  │
  │ Validate request
  ▼
RepaymentService.applyRepayment()
  │
  ├─► PaymentRepository.existsByExternalTxnId()
  │   │
  │   └─► If exists: throw DuplicateTransactionException ❌
  │       (Idempotency check at Payment level!)
  │
  ├─► PaymentRepository.save()
  │   └─► Create ONE Payment entity (parent record)
  │
  ├─► Get unpaid installments (DUE/LATE/PARTIAL)
  │   └─► Sort by installment number
  │
  ├─► For each unpaid installment:
  │   │
  │   ├─► Calculate amountDue for this installment
  │   │
  │   ├─► Determine amountForThisInstallment
  │   │   └─► min(remainingAmount, amountDue)
  │   │
  │   ├─► Create PaymentAllocation record ✅ (NEW)
  │   │   ├─► payment_id (FK to Payment)
  │   │   ├─► installment_id (FK to Installment)
  │   │   ├─► amount_applied
  │   │   ├─► balance_after_installment
  │   │   └─► allocation_index (sequence)
  │   │
  │   ├─► Update installment status (PAID/PARTIAL)
  │   │
  │   ├─► DUAL-WRITE: Create legacy Repayment ✅ (backward compat)
  │   │   └─► For migration period only
  │   │
  │   └─► Reduce remainingAmount
  │
  ├─► InstallmentRepository.saveAll()
  │
  └─► Return RepaymentResponse
      │
      ▼
    Client

**Key Changes:**
- ONE Payment parent → N PaymentAllocation children
- Complete ledger: every rupee tracked
- No data loss when payment spans installments
- Dual-write ensures backward compatibility
```

---

### Flow 3: Mid-Loan Rate Change

```
Client
  │
  │ PUT /loans/{loanId}/schedule/rate-change
  │ { newRate, effectiveFromInstallment }
  ▼
ScheduleController.updateScheduleAfterRateChange()
  │
  ▼
ScheduleService.updateScheduleAfterRateChange()
  │
  ├─► Calculate remaining principal
  │   │
  │   └─► Sum principal of all unpaid installments
  │       from effectiveFromInstallment onwards
  │
  ├─► Calculate new EMI
  │   │
  │   └─► Using: remaining principal, new rate,
  │       remaining tenure
  │
  ├─► For each future installment:
  │   │
  │   ├─► Recalculate interest component
  │   │
  │   ├─► Recalculate principal component
  │   │
  │   ├─► Update totalAmount
  │   │
  │   └─► Update balanceRemaining
  │
  ├─► InstallmentRepository.saveAll()
  │
  └─► Return RateChangeResponse
      │
      ▼
    Client

Note: Past/paid installments remain unchanged!
```

---

## Service Layer Interactions

```
┌───────────────────────────────────────────────────────────────┐
│                        Service Layer                          │
│                                                               │
│  ┌──────────────┐                                            │
│  │ LoanService  │                                            │
│  └──────┬───────┘                                            │
│         │                                                     │
│         ├──────► ScheduleService.generateSchedule()          │
│         │                                                     │
│         └──────► ChargeService.applyForeclosureCharge()      │
│                                                               │
│  ┌──────────────┐                                            │
│  │RepaymentSvc  │                                            │
│  └──────┬───────┘                                            │
│         │                                                     │
│         └──────► RepaymentRepository (idempotency check)     │
│                                                               │
│  ┌──────────────┐                                            │
│  │ ChargeSvc    │                                            │
│  └──────┬───────┘                                            │
│         │                                                     │
│         ├──────► InstallmentRepository (check overdue)       │
│         │                                                     │
│         └──────► LoanAccount.addCharge()                     │
│                                                               │
└───────────────────────────────────────────────────────────────┘
```

---

## Transaction Management

```
@Transactional boundaries:

┌─────────────────────────────────────────────────────────────┐
│  Transaction 1: Create Loan                                 │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ 1. Create InterestRate                               │  │
│  │ 2. Create LoanAccount                                │  │
│  │ 3. Generate Installments (bulk)                      │  │
│  │ 4. Save all                                          │  │
│  │                                                       │  │
│  │ COMMIT or ROLLBACK (all or nothing)                  │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│  Transaction 2: Apply Repayment                             │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ 1. Check duplicate (idempotency)                     │  │
│  │ 2. Create Repayment                                  │  │
│  │ 3. Update Installment statuses                       │  │
│  │ 4. Link repayment to installments                    │  │
│  │                                                       │  │
│  │ COMMIT or ROLLBACK (all or nothing)                  │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘

Optimistic Locking (Concurrency Control):
  LoanAccount.version field
  - Auto-incremented on each update
  - Throws exception if version mismatch
  - Prevents lost updates
```

---

## Error Handling Flow

```
                  Controller
                      │
                      │ Request
                      ▼
                   Service
                      │
        ┌─────────────┼─────────────┐
        │             │             │
   Success?        Exception?    Validation?
        │             │             │
        ▼             ▼             ▼
    Response    Custom Exception  Bean Validation
        │             │             Exception
        │             ▼             │
        │    GlobalExceptionHandler │
        │             │             │
        │     ┌───────┴─────────────┘
        │     │
        │     ├─► ResourceNotFoundException → 404
        │     ├─► DuplicateTransactionException → 409
        │     ├─► InvalidOperationException → 400
        │     └─► ValidationException → 400
        │             │
        └─────────────┴────► ErrorResponse
                              │
                              ▼
                            Client
```

---

## Data Consistency Guarantees

### 1. Idempotency
```
Request 1: transactionId = "TXN123"
  ├─► Check DB: Not exists
  ├─► Save repayment
  └─► Success ✓

Request 2: transactionId = "TXN123" (duplicate)
  ├─► Check DB: EXISTS
  └─► Throw DuplicateTransactionException ✗
```

### 2. Optimistic Locking
```
User A: Read LoanAccount (version = 1)
User B: Read LoanAccount (version = 1)

User A: Update → version = 2 ✓
User B: Update → version mismatch ✗
        (Expected v1, found v2)
        Throw OptimisticLockException
```

### 3. Transaction Isolation
```
Transaction 1: Apply Repayment
  BEGIN
    - Check balance
    - Create repayment
    - Update installment
  COMMIT ✓

Transaction 2: Check balance (concurrent)
  - Sees consistent state
  - Either before or after Transaction 1
  - Never partial state
```

---

## Security Considerations

```
┌──────────────────────────────────────────────────┐
│           Current Implementation                 │
├──────────────────────────────────────────────────┤
│ ✓ Input Validation (Bean Validation)            │
│ ✓ Exception Handling (no sensitive data leak)   │
│ ✓ Transaction Management                         │
│ ✓ Database Constraints                           │
└──────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────┐
│          Production Enhancements                 │
├──────────────────────────────────────────────────┤
│ □ Spring Security (Authentication)               │
│ □ JWT Token-based Authorization                  │
│ □ Role-based Access Control (RBAC)              │
│ □ API Rate Limiting                              │
│ □ HTTPS/TLS                                      │
│ □ Audit Logging                                  │
│ □ Data Encryption at Rest                        │
└──────────────────────────────────────────────────┘
```

---

## Scalability Path

```
Current: Monolith
┌─────────────────────────────────┐
│  Single Spring Boot Application │
│  - Controllers                   │
│  - Services                      │
│  - Repositories                  │
│  - H2 Database                   │
└─────────────────────────────────┘

Future: Microservices (if needed)
┌───────────────┐  ┌───────────────┐  ┌───────────────┐
│Loan Service   │  │Payment Service│  │Charge Service │
│- Create loan  │  │- Process pay  │  │- Apply fees   │
│- Foreclose    │  │- History      │  │- Calculate    │
└───────┬───────┘  └───────┬───────┘  └───────┬───────┘
        │                  │                  │
        └──────────────────┴──────────────────┘
                           │
                    ┌──────▼───────┐
                    │ API Gateway  │
                    └──────────────┘
```

---

## Performance Optimization Points

```
1. Database Indexes
   ✓ customer_id
   ✓ loan_id
   ✓ transaction_id (legacy Repayment table)
   ✓ external_txn_id (NEW: Payment table)
   ✓ installment due_date
   ✓ payment_date (NEW: Payment table)
   ✓ payment_id (NEW: PaymentAllocation table)
   ✓ installment_id (NEW: PaymentAllocation table)

2. Lazy Loading
   ✓ Customer → LoanAccounts
   ✓ LoanAccount → Installments
   ✓ LoanAccount → Charges
   ✓ LoanAccount → Payments (NEW)
   ✓ Payment → PaymentAllocations (NEW)
   ✓ Installment → PaymentAllocations (NEW)

3. Query Optimization
   - Use findByXXX methods (Spring Data)
   - Avoid N+1 queries
   - Use @EntityGraph for eager fetch (when needed)
   - Custom queries with JOIN FETCH for allocations

4. Caching (Future)
   - Customer data
   - Loan interest rates
   - Configuration

5. Async Processing (Future)
   - Late fee calculation
   - Report generation
   - Email notifications
```

---

## Monitoring & Observability

```
Current Setup:
  ├─► Spring Boot Actuator (ready to enable)
  ├─► Logging (SLF4J/Logback)
  └─► H2 Console

Production Setup:
  ├─► Prometheus (metrics)
  ├─► Grafana (dashboards)
  ├─► ELK Stack (log aggregation)
  ├─► APM (Application Performance Monitoring)
  └─► Health checks
```

---

---

## Ledger-Style Payment Architecture

### Why the Change?

**Problem with Old Design:**
```
Payment: ₹200
Installment 1 (₹171.56) → PAID
Installment 2 (₹171.56) → ₹28.44 paid

Issue: ONE Repayment record tried to represent ₹200 
       spanning TWO installments
       → balanceAfterPayment was overwritten
       → Historical data lost ❌
```

**New Ledger Design:**
```
Payment (parent)
├─ external_txn_id: "TXN123" ✅ Clean idempotency
├─ amount_total: 200.00
└─ allocations:
   ├─ Allocation 1 → Installment 1: ₹171.56 (balance: 0.00)
   └─ Allocation 2 → Installment 2: ₹28.44 (balance: 143.12)

Benefits:
✅ Complete audit trail
✅ Accurate historical balances
✅ Scalable for refunds, disputes, adjustments
✅ Banking industry standard
```

### Migration Strategy (Dual-Write)

**Phase 1: Deploy NEW Code (CURRENT)**
- ✅ New tables created: `payments`, `payment_allocations`
- ✅ Service writes to BOTH old and new tables
- ✅ Controller reads from NEW table (fallback to OLD)
- ✅ Existing repayments still work (backward compatible)

**Phase 2: Backfill (Future - Optional)**
```sql
-- For each existing repayment, create:
-- 1. ONE Payment record
-- 2. ONE PaymentAllocation record
-- This converts old data to new format
```

**Phase 3: Read-Only Old Table (Future)**
- Stop writing to `repayments` table
- Keep for historical data only
- All new payments use ledger architecture

**Phase 4: Retire (Optional, after 6+ months)**
- Archive old `repayments` table
- Fully migrate to ledger architecture

### API Endpoints

**Existing Endpoints (Unchanged):**
- `POST /loans/{loanId}/repayments` - Apply payment (now uses ledger internally)
- `GET /loans/{loanId}/repayments` - Get repayment history (auto-detects new/old format)
- `GET /loans/{loanId}/repayments/installment/{number}` - Installment-specific history

**New Payment-Centric Endpoint:**
- `GET /loans/{loanId}/payments` - Payment-centric view
  ```json
  {
    "payments": [
      {
        "paymentId": 42,
        "transactionId": "TXN123",
        "totalAmount": 200.00,
        "paymentDate": "2025-11-11",
        "mode": "UPI",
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

### Database Schema

**New Tables:**
```sql
CREATE TABLE payments (
  id BIGSERIAL PRIMARY KEY,
  external_txn_id VARCHAR(255) UNIQUE NOT NULL,
  loan_id BIGINT NOT NULL,
  amount_total DECIMAL(15,2) NOT NULL,
  payment_date DATE NOT NULL,
  mode VARCHAR(50) NOT NULL,
  created_at TIMESTAMP NOT NULL,
  FOREIGN KEY (loan_id) REFERENCES loan_accounts(id)
);

CREATE TABLE payment_allocations (
  id BIGSERIAL PRIMARY KEY,
  payment_id BIGINT NOT NULL,
  installment_id BIGINT NOT NULL,
  amount_applied DECIMAL(15,2) NOT NULL,
  balance_after_installment DECIMAL(15,2) NOT NULL,
  allocation_index INTEGER NOT NULL,
  FOREIGN KEY (payment_id) REFERENCES payments(id),
  FOREIGN KEY (installment_id) REFERENCES installments(id),
  UNIQUE (payment_id, allocation_index)
);

-- Indexes for performance
CREATE INDEX idx_external_txn ON payments(external_txn_id);
CREATE INDEX idx_payment_loan_id ON payments(loan_id);
CREATE INDEX idx_payment_date ON payments(payment_date);
CREATE INDEX idx_alloc_payment_id ON payment_allocations(payment_id);
CREATE INDEX idx_alloc_installment_id ON payment_allocations(installment_id);
```

**Legacy Table (Maintained for backward compatibility):**
```sql
-- repayments table still exists
-- New code writes to BOTH tables
```

---

This architecture is designed to be:
- ✅ **Maintainable**: Clear separation of concerns
- ✅ **Scalable**: Can evolve to microservices
- ✅ **Testable**: Each layer can be tested independently
- ✅ **Extensible**: Easy to add new features (refunds, disputes, etc.)
- ✅ **Production-Ready**: Banking industry standards implemented
- ✅ **Auditable**: Complete ledger-style payment tracking
- ✅ **Backward Compatible**: Dual-write during migration period


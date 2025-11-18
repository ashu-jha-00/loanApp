# Loan Management System

A comprehensive Spring Boot application for managing loan accounts, installments, repayments, and charges.

## Table of Contents
- [Features](#features)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Setup and Installation](#setup-and-installation)
- [API Endpoints](#api-endpoints)
- [Key Design Decisions](#key-design-decisions)
- [Database Schema](#database-schema)

## Features

### Core Functionality
- **Loan Account Management**: Create and manage loan accounts with different interest types (Fixed, Floating, Step-up)
- **EMI Schedule Generation**: Automatic generation of EMI schedules using reducing balance method
- **Repayment Processing**: Handle loan repayments with idempotency support
- **Charge Management**: Apply late fees and foreclosure charges
- **Interest Rate Changes**: Support for mid-loan interest rate changes with schedule recalculation
- **Loan Foreclosure**: Close loans early with appropriate charges

### Advanced Features
- **Idempotent Payments**: Prevent duplicate payments using transaction IDs
- **Partial Payments**: Support for partial installment payments
- **Step-up EMIs**: Handle loans with gradually increasing EMIs
- **Optimistic Locking**: Prevent concurrent update issues using `@Version`
- **Late Fee Automation**: Automatic late fee application for overdue installments
- **Historical Tracking**: Maintain original and revised schedules for audit purposes

## Architecture

The application follows a layered architecture:

```
┌─────────────────────────────────────────┐
│          Controllers Layer              │  ← REST API endpoints
├─────────────────────────────────────────┤
│          Service Layer                  │  ← Business logic
├─────────────────────────────────────────┤
│          Repository Layer               │  ← Data access
├─────────────────────────────────────────┤
│          Entity Layer                   │  ← Domain models
└─────────────────────────────────────────┘
```

### Package Structure
```
com.loan.app/
├── entities/           # JPA entities
│   ├── Customer.java
│   ├── LoanAccount.java
│   ├── Installment.java
│   ├── Repayment.java
│   ├── InterestRate.java
│   └── Charge.java
├── enums/             # Enumerations
│   ├── LoanStatus.java
│   ├── InstallmentStatus.java
│   ├── InterestType.java
│   └── ChargeType.java
├── repositories/      # Data access
│   ├── CustomerRepository.java
│   ├── LoanAccountRepository.java
│   ├── InstallmentRepository.java
│   ├── RepaymentRepository.java
│   └── ChargeRepository.java
├── services/          # Business logic
│   ├── LoanService.java
│   ├── ScheduleService.java
│   ├── RepaymentService.java
│   └── ChargeService.java
├── controllers/       # REST APIs
│   ├── LoanController.java
│   ├── ScheduleController.java
│   ├── RepaymentController.java
│   └── ChargeController.java
├── dto/              # Data Transfer Objects
├── exceptions/       # Custom exceptions
└── LoanappApplication.java
```

## Tech Stack

- **Framework**: Spring Boot 2.7.10
- **Language**: Java 17
- **Database**: H2 (in-memory)
- **ORM**: Spring Data JPA / Hibernate
- **Build Tool**: Maven
- **Validation**: JSR-303 Bean Validation

## Setup and Installation

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Running the Application

1. **Clone the repository**
```bash
cd loanappartifact
```

2. **Build the project**
```bash
mvnw clean install
```

3. **Run the application**
```bash
mvnw spring-boot:run
```

4. **Access the application**
- API Base URL: `http://localhost:8080`
- H2 Console: `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:mem:loandb`
  - Username: `sa`
  - Password: (leave empty)

## API Endpoints

### 1. Loan Management

#### Create Loan
```http
POST /loans
Content-Type: application/json

{
  "customerId": "CUST123",
  "principal": 500000,
  "tenureMonths": 24,
  "interestRate": 12.5,
  "interestType": "FIXED"
}
```

**Response:**
```json
{
  "loanId": "LOAN789",
  "message": "Loan created successfully",
  "status": "ACTIVE"
}
```

#### Foreclose Loan
```http
POST /loans/{loanId}/foreclose
Content-Type: application/json

{
  "foreclosureDate": "2025-11-01"
}
```

**Response:**
```json
{
  "message": "Loan foreclosed successfully",
  "foreclosureAmount": 524000,
  "status": "FORECLOSED"
}
```

#### Get Loan Details
```http
GET /loans/{loanId}
```

### 2. Schedule Management

#### Get Loan Schedule
```http
GET /loans/{loanId}/schedule
```

**Response:**
```json
{
  "loanId": "LOAN789",
  "schedule": [
    {
      "installmentNumber": 1,
      "dueDate": "2025-07-01",
      "principal": 20000,
      "interest": 5200,
      "total": 25200,
      "status": "DUE"
    }
  ]
}
```

#### Update Schedule After Rate Change
```http
PUT /loans/{loanId}/schedule/rate-change
Content-Type: application/json

{
  "newInterestRate": 13.0,
  "effectiveFromInstallment": 5
}
```

**Response:**
```json
{
  "message": "Schedule updated successfully",
  "updatedFrom": 5
}
```

### 3. Repayment Management

#### Apply Repayment
```http
POST /loans/{loanId}/repayments
Content-Type: application/json

{
  "amountPaid": 25200,
  "paymentDate": "2025-07-01",
  "mode": "UPI",
  "transactionId": "TXN123456789"
}
```

**Response:**
```json
{
  "installmentNumber": 1,
  "status": "PAID",
  "message": "Repayment applied to installment 1"
}
```

#### Get Repayment History
```http
GET /loans/{loanId}/repayments
```

**Response:**
```json
{
  "repayments": [
    {
      "installment": 1,
      "amount": 25200,
      "date": "2025-07-01",
      "mode": "UPI",
      "transactionId": "TXN123456789"
    }
  ]
}
```

### 4. Charge Management

#### Apply Late Fee
```http
POST /loans/{loanId}/charges/late-fee
Content-Type: application/json

{
  "installmentNumber": 2
}
```

**Response:**
```json
{
  "message": "Late fee applied to installment 2",
  "chargeAmount": 500
}
```

#### Apply Foreclosure Charge
```http
POST /loans/{loanId}/charges/foreclosure
Content-Type: application/json

{
  "foreclosureDate": "2025-10-15"
}
```

**Response:**
```json
{
  "message": "Foreclosure charge applied",
  "chargeAmount": 2000
}
```

## Key Design Decisions

### 1. Idempotency
**Problem**: What if a customer accidentally clicks payment twice?

**Solution**: Every repayment must include a unique `transactionId`. The system checks if the transaction has already been processed before applying payment.

```java
if (repaymentRepository.existsByTransactionId(transactionId)) {
    throw new DuplicateTransactionException("Already processed");
}
```

### 2. Step-up EMIs
**Problem**: How to support loans where EMIs increase gradually?

**Solution**: `InterestRate` entity has a `steppedRates` map:
```java
Map<Integer, Double> steppedRates = {
  1: 12.0,    // 12% for months 1-12
  13: 13.5    // 13.5% from month 13 onwards
}
```

### 3. Mid-Loan Rate Changes
**Problem**: What if interest rate changes midway?

**Solution**: Only future installments are recalculated. Past and paid installments remain unchanged. Both original and revised schedules are maintained for audit purposes.

### 4. Concurrency Handling
**Problem**: Multiple users paying simultaneously

**Solution**: 
- `@Version` field for optimistic locking
- Row-level locking in database
- Transaction management with `@Transactional`

### 5. Partial Payments
**Problem**: What if customer pays less than EMI amount?

**Solution**: `Installment` entity tracks `balanceRemaining`. Status changes to `PARTIAL` until fully paid.

## Database Schema

### Key Entities

**Customer**
- `id` (PK)
- `customer_id` (Unique)
- `name`
- `email`

**LoanAccount**
- `id` (PK)
- `loan_id` (Unique)
- `customer_id` (FK)
- `principal`
- `tenure_months`
- `start_date`
- `status` (ACTIVE/CLOSED/FORECLOSED)
- `version` (for optimistic locking)

**Installment**
- `id` (PK)
- `loan_id` (FK)
- `installment_number`
- `due_date`
- `principal_component`
- `interest_component`
- `total_amount`
- `balance_remaining`
- `status` (DUE/PAID/LATE/PARTIAL)

**Repayment**
- `id` (PK)
- `amount`
- `payment_date`
- `mode`
- `transaction_id` (Unique - for idempotency)

**Charge**
- `id` (PK)
- `loan_id` (FK)
- `type` (LATE_FEE/FORECLOSURE)
- `amount`
- `applied_date`

**InterestRate**
- `id` (PK)
- `type` (FIXED/FLOATING/STEP)
- `base_rate`
- `stepped_rates` (Map for step-up rates)

## EMI Calculation

The application uses the **Reducing Balance Method**:

```
EMI = [P × R × (1+R)^N] / [(1+R)^N - 1]

Where:
P = Principal amount
R = Monthly interest rate (Annual Rate / 12 / 100)
N = Number of months
```

For each installment:
- **Interest Component** = Remaining Principal × Monthly Rate
- **Principal Component** = EMI - Interest Component

## Error Handling

The application includes comprehensive error handling:

- `ResourceNotFoundException`: 404 - Entity not found
- `DuplicateTransactionException`: 409 - Duplicate payment attempt
- `InvalidOperationException`: 400 - Business rule violation
- Global exception handler with proper HTTP status codes

## Testing

You can test the APIs using:
- **Postman** (import the collection)
- **cURL**
- **H2 Console** (for database inspection)

### Sample Test Flow

1. Create a customer (manually insert in H2)
```sql
INSERT INTO customers (id, customer_id, name, email) 
VALUES (1, 'CUST001', 'John Doe', 'john@example.com');
```

2. Create a loan using API
3. View schedule
4. Make repayments
5. Check repayment history

## Future Enhancements

- [ ] Add customer creation API
- [ ] Implement scheduled jobs for auto-applying late fees
- [ ] Add support for multiple loan types (home, personal, auto)
- [ ] Implement audit logging
- [ ] Add API documentation with Swagger/OpenAPI
- [ ] Add comprehensive unit and integration tests
- [ ] Support for prepayments and partial foreclosure
- [ ] Email/SMS notifications for due dates
- [ ] Multi-tenancy support

## License

This is a sample project for educational/interview purposes.

## Author

Created as part of a Low-Level Design exercise for Loan Management System.


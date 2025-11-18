# 🧪 Liquibase Migration Testing Guide

## 📋 What Was Created

### ✅ Files Created
1. **`src/main/resources/db/changelog/db.changelog-master.yaml`** - Master changelog file
2. **`src/main/resources/db/changelog/V1_1_create_payment_tables.yaml`** - Phase 1: Create tables
3. **`src/main/resources/db/changelog/V1_2_backfill_payment_data.yaml`** - Phase 2: Backfill data
4. **`src/main/resources/db/changelog/V1_3_add_backward_links.yaml`** - Phase 3: Backward compatibility

### ✅ Files Updated
1. **`pom.xml`** - Added Liquibase dependency
2. **`application.properties`** - Enabled Liquibase
3. **`application-docker.properties`** - Changed DDL-auto to 'validate'

---

## 🎯 What Liquibase Will Do

When you start the application, Liquibase will automatically:

### Phase 1: Create New Tables (V1_1)
```sql
✅ Create 'payments' table
✅ Create 'payment_allocations' table
✅ Add foreign keys and unique constraints
✅ Create performance indexes
✅ Tag database: 'pre-ledger-migration'
```

### Phase 2: Backfill Data (V1_2)
```sql
✅ Migrate existing repayments → payments table
✅ Create payment_allocations from repayments
✅ Handle transaction ID suffixes (-P2, -P3)
✅ Tag database: 'post-backfill-migration'
```

### Phase 3: Add Backward Links (V1_3)
```sql
✅ Add payment_id column to repayments
✅ Link existing repayments to payments
✅ Create v_payment_summary view
✅ Tag database: 'ledger-migration-complete'
```

---

## 🚀 Step-by-Step Testing

### Step 1: Ensure Docker is Running

```bash
# Check if Docker containers are running
docker ps

# If not, start them
cd loanappartifact
docker-compose up -d
```

### Step 2: Verify Database Connection

```bash
# Connect to PostgreSQL
docker exec -it loan-postgres-db psql -U loanapp -d loandb

# Inside psql, check existing tables
\dt

# You should see tables like: customers, loan_accounts, installments, repayments
# Exit psql
\q
```

### Step 3: Start Application with Liquibase

```bash
# Clean build
./mvnw clean package -DskipTests

# Start application (Liquibase will run automatically)
./mvnw spring-boot:run -Dspring-boot.run.profiles=docker
```

### Step 4: Watch Liquibase Logs

Look for these log messages during startup:

```
INFO liquibase.lockservice : Successfully acquired change log lock
INFO liquibase.changelog : Reading from databasechangelog
INFO liquibase.changelog : db/changelog/V1_1_create_payment_tables.yaml::1-create-payments-table::ashutosh ran successfully
INFO liquibase.changelog : db/changelog/V1_1_create_payment_tables.yaml::2-add-external-txn-unique-constraint::ashutosh ran successfully
...
INFO liquibase.changelog : ChangeSet db/changelog/V1_2_backfill_payment_data.yaml::9-backfill-payments-from-repayments::ashutosh ran successfully
...
INFO liquibase.lockservice : Successfully released change log lock
```

### Step 5: Verify Migration Success

#### Check Liquibase Tracking Table
```sql
-- Connect to database
docker exec -it loan-postgres-db psql -U loanapp -d loandb

-- View all applied changeSets
SELECT id, author, filename, dateexecuted, tag 
FROM databasechangelog 
ORDER BY dateexecuted;

-- You should see 16 rows (changeSets 1-16)
```

#### Check New Tables
```sql
-- Verify new tables exist
\dt payments*

-- Should show:
-- payments
-- payment_allocations

-- Check table structure
\d payments
\d payment_allocations
```

#### Check Backfilled Data
```sql
-- Count records in new tables
SELECT COUNT(*) FROM payments;
SELECT COUNT(*) FROM payment_allocations;

-- View sample data
SELECT * FROM payments LIMIT 5;
SELECT * FROM payment_allocations LIMIT 5;
```

#### Verify Data Consistency
```sql
-- Check that allocations sum to payment totals
SELECT 
  p.external_txn_id,
  p.amount_total AS payment_total,
  SUM(pa.amount_applied) AS allocated_total,
  p.amount_total - SUM(pa.amount_applied) AS difference
FROM payments p
LEFT JOIN payment_allocations pa ON p.id = pa.payment_id
GROUP BY p.id, p.external_txn_id, p.amount_total
HAVING p.amount_total != COALESCE(SUM(pa.amount_applied), 0);

-- Should return 0 rows (perfect consistency)
```

#### Check Backward Links
```sql
-- Verify repayments are linked to payments
SELECT 
  r.id,
  r.transaction_id,
  r.payment_id,
  p.external_txn_id
FROM repayments r
LEFT JOIN payments p ON r.payment_id = p.id
LIMIT 10;

-- All repayments should have payment_id populated
```

---

## 🧪 Test Application Endpoints

### Test 1: Create a New Loan
```bash
curl -X POST http://localhost:8080/loans \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST001",
    "principal": 10000,
    "tenureMonths": 6,
    "interestRate": 12.0,
    "interestType": "FIXED"
  }'
```

### Test 2: Apply Payment (Should Use New Ledger)
```bash
# Save the loanId from above, then:
curl -X POST http://localhost:8080/loans/{loanId}/repayments \
  -H "Content-Type: application/json" \
  -d '{
    "amountPaid": 3500,
    "paymentDate": "2025-11-12",
    "mode": "UPI",
    "transactionId": "TXN_LIQUIBASE_TEST_001"
  }'
```

### Test 3: Verify Payment Was Created in New Tables
```sql
-- In psql
SELECT * FROM payments WHERE external_txn_id = 'TXN_LIQUIBASE_TEST_001';

SELECT pa.*, i.installment_number 
FROM payment_allocations pa
JOIN installments i ON pa.installment_id = i.id
WHERE pa.payment_id = (
  SELECT id FROM payments WHERE external_txn_id = 'TXN_LIQUIBASE_TEST_001'
);
```

### Test 4: Check Repayment History (Should Read from New Tables)
```bash
curl http://localhost:8080/loans/{loanId}/repayments

# Should return payment history including:
# - balanceAfterPayment (historical snapshot)
# - Correctly sorted by installment number
```

### Test 5: Test New Payment-Centric Endpoint
```bash
curl http://localhost:8080/loans/{loanId}/payments

# Should return payment-centric view with allocations
```

---

## 🔍 Troubleshooting

### Issue 1: "liquibase.exception.LockException"
**Cause**: Another instance holds the Liquibase lock

**Solution**:
```sql
-- Connect to database
docker exec -it loan-postgres-db psql -U loanapp -d loandb

-- Check lock status
SELECT * FROM databasechangeloglock;

-- If locked = true, release it
UPDATE databasechangeloglock SET locked = false, lockgranted = NULL, lockedby = NULL;
```

### Issue 2: "Checksum validation failed"
**Cause**: Changelog file was modified after being executed

**Solution**:
```sql
-- Clear the checksum (only in dev!)
UPDATE databasechangelog SET md5sum = NULL WHERE id = 'problematic-changeset-id';

-- Or rollback and re-run
./mvnw liquibase:rollbackCount -Dliquibase.rollbackCount=1
```

### Issue 3: Migration Fails Partway
**Cause**: Database constraint violation or SQL error

**Solution**:
```bash
# Check Liquibase logs
grep ERROR logs/application.log | grep liquibase

# Rollback to last working tag
./mvnw liquibase:rollback -Dliquibase.rollbackTag=pre-ledger-migration

# Fix the issue in changelog file
# Re-run migration
./mvnw spring-boot:run
```

### Issue 4: "Table already exists"
**Cause**: Tables were created by Hibernate before Liquibase ran

**Solution**:
```sql
-- Option 1: Drop new tables (if empty)
DROP TABLE IF EXISTS payment_allocations CASCADE;
DROP TABLE IF EXISTS payments CASCADE;

-- Option 2: Mark changeSets as already executed
INSERT INTO databasechangelog (id, author, filename, dateexecuted, orderexecuted, exectype, md5sum, description)
VALUES ('1-create-payments-table', 'ashutosh', 'db/changelog/V1_1_create_payment_tables.yaml', NOW(), 1, 'EXECUTED', NULL, 'createTable tableName=payments');
-- Repeat for other changeSets...
```

---

## 🔄 Rollback Testing

### Rollback All Phases
```bash
# Rollback to pre-migration state
./mvnw liquibase:rollback -Dliquibase.rollbackTag=pre-ledger-migration

# Verify tables are gone
docker exec -it loan-postgres-db psql -U loanapp -d loandb -c "\dt payments*"
# Should return: Did not find any relation named "payments*"
```

### Rollback Only Phase 3
```bash
# Rollback to post-backfill
./mvnw liquibase:rollback -Dliquibase.rollbackTag=post-backfill-migration

# payment_id column should be removed from repayments
# v_payment_summary view should be dropped
```

### Preview Rollback (Dry Run)
```bash
# See what SQL will be executed without running it
./mvnw liquibase:rollbackSQL -Dliquibase.rollbackTag=pre-ledger-migration
```

---

## ✅ Success Criteria

After migration, you should have:

- [ ] ✅ `payments` table created with proper constraints
- [ ] ✅ `payment_allocations` table created with foreign keys
- [ ] ✅ All indexes created (8 indexes total)
- [ ] ✅ Existing repayments backfilled to new tables
- [ ] ✅ Data consistency: allocations sum equals payment total
- [ ] ✅ `payment_id` column added to repayments
- [ ] ✅ `v_payment_summary` view created
- [ ] ✅ 3 database tags created
- [ ] ✅ 16 changeSets executed successfully
- [ ] ✅ Application starts without errors
- [ ] ✅ New payments use ledger architecture
- [ ] ✅ Repayment history API works correctly

---

## 📊 Useful Queries

### View Liquibase Execution History
```sql
SELECT 
  orderexecuted,
  id,
  author,
  filename,
  dateexecuted,
  exectype,
  tag
FROM databasechangelog 
ORDER BY orderexecuted;
```

### Check Migration Performance
```sql
SELECT 
  filename,
  COUNT(*) as changeset_count,
  MIN(dateexecuted) as first_executed,
  MAX(dateexecuted) as last_executed,
  MAX(dateexecuted) - MIN(dateexecuted) as duration
FROM databasechangelog
GROUP BY filename
ORDER BY first_executed;
```

### View Payment Distribution
```sql
SELECT 
  p.external_txn_id,
  p.amount_total,
  COUNT(pa.id) as installments_affected,
  STRING_AGG(i.installment_number::text, ', ' ORDER BY i.installment_number) as installment_numbers
FROM payments p
LEFT JOIN payment_allocations pa ON p.id = pa.payment_id
LEFT JOIN installments i ON pa.installment_id = i.id
GROUP BY p.id, p.external_txn_id, p.amount_total
ORDER BY p.id DESC
LIMIT 10;
```

---

## 🎓 Next Steps

1. ✅ Test migration in dev (this guide)
2. ⏳ Create staging environment with production data copy
3. ⏳ Run migration on staging
4. ⏳ Verify data consistency on staging
5. ⏳ Performance test on staging
6. ⏳ Plan production deployment window
7. ⏳ Execute production migration
8. ⏳ Monitor post-migration

---

**Happy Testing! 🚀**

For questions or issues, refer to:
- `LEDGER_MIGRATION.md` - Migration architecture
- `DEPLOYMENT_GUIDE.md` - Production deployment
- `ARCHITECTURE.md` - System design


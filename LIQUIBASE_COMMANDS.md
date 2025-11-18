# 📋 Liquibase Command Reference

## 🚀 Quick Commands

### Start Application (Liquibase runs automatically)
```bash
./mvnw spring-boot:run
```

### Manual Migration Commands
```bash
# Apply all pending changeSets
./mvnw liquibase:update

# Show what will be executed (dry run)
./mvnw liquibase:status

# Preview SQL without executing
./mvnw liquibase:updateSQL

# View help
./mvnw liquibase:help
```

---

## 🔄 Rollback Commands

### Rollback by Count
```bash
# Rollback last changeSet
./mvnw liquibase:rollbackCount -Dliquibase.rollbackCount=1

# Rollback last 3 changeSets
./mvnw liquibase:rollbackCount -Dliquibase.rollbackCount=3

# Preview rollback SQL
./mvnw liquibase:rollbackCountSQL -Dliquibase.rollbackCount=3
```

### Rollback by Tag
```bash
# Rollback to specific tag
./mvnw liquibase:rollback -Dliquibase.rollbackTag=pre-ledger-migration

# Other available tags:
#   - pre-ledger-migration
#   - post-backfill-migration
#   - ledger-migration-complete

# Preview rollback SQL
./mvnw liquibase:rollbackSQL -Dliquibase.rollbackTag=pre-ledger-migration
```

### Rollback by Date
```bash
# Rollback all changes after a date
./mvnw liquibase:rollbackToDate -Dliquibase.rollbackDate=2025-11-11

# Preview
./mvnw liquibase:rollbackToDateSQL -Dliquibase.rollbackDate=2025-11-11
```

---

## 🔍 Information Commands

### View Status
```bash
# Show pending changeSets
./mvnw liquibase:status

# Show history
./mvnw liquibase:history
```

### Generate Documentation
```bash
# Generate database documentation
./mvnw liquibase:dbDoc -Dliquibase.outputDirectory=target/liquibase-docs
```

### Diff Commands
```bash
# Compare two databases
./mvnw liquibase:diff \
  -Dliquibase.referenceUrl=jdbc:postgresql://localhost:5433/loandb_staging \
  -Dliquibase.referenceUsername=loanapp \
  -Dliquibase.referencePassword=loanapp123
```

---

## 🏷️ Tag Commands

### Create Tag
```bash
# Tag current database state
./mvnw liquibase:tag -Dliquibase.tag=my-custom-tag

# Tags already created by migration:
#   - pre-ledger-migration
#   - post-backfill-migration
#   - ledger-migration-complete
```

### List Tags
```sql
-- In psql
SELECT DISTINCT tag FROM databasechangelog WHERE tag IS NOT NULL;
```

---

## 🔧 Maintenance Commands

### Clear Checksums
```bash
# Clear checksums (allows re-execution)
./mvnw liquibase:clearCheckSums

# Use carefully! Only in dev environment
```

### Release Locks
```bash
# Release all locks (if stuck)
./mvnw liquibase:releaseLocks
```

### Drop All
```bash
# ⚠️ DANGEROUS: Drop all database objects
./mvnw liquibase:dropAll

# Only use in dev/test environments!
```

### Sync Changelog
```bash
# Mark changeSets as executed without running them
./mvnw liquibase:changelogSync

# Use when tables already exist
```

---

## 📊 Database Commands

### Connect to Database
```bash
# Via Docker
docker exec -it loan-postgres-db psql -U loanapp -d loandb

# Direct connection
psql -h localhost -p 5433 -U loanapp -d loandb
```

### Useful SQL Queries
```sql
-- View all executed changeSets
SELECT id, author, filename, dateexecuted, tag, exectype
FROM databasechangelog
ORDER BY dateexecuted;

-- Check lock status
SELECT * FROM databasechangeloglock;

-- Release lock manually (if needed)
UPDATE databasechangeloglock SET locked = false, lockgranted = NULL, lockedby = NULL;

-- Count changeSets by file
SELECT 
  filename, 
  COUNT(*) as changesets,
  MIN(dateexecuted) as first_run,
  MAX(dateexecuted) as last_run
FROM databasechangelog
GROUP BY filename
ORDER BY first_run;

-- View tagged states
SELECT id, author, filename, tag, dateexecuted
FROM databasechangelog
WHERE tag IS NOT NULL
ORDER BY dateexecuted;
```

---

## 🎯 Common Workflows

### Fresh Install
```bash
# 1. Start database
docker-compose up -d

# 2. Run migration
./mvnw spring-boot:run

# Tables created automatically!
```

### Rollback and Retry
```bash
# 1. Rollback
./mvnw liquibase:rollback -Dliquibase.rollbackTag=pre-ledger-migration

# 2. Fix changelog files if needed
# (edit YAML files)

# 3. Re-run migration
./mvnw liquibase:update
```

### Test Idempotency
```bash
# 1. Run once
./mvnw liquibase:update

# 2. Run again (should skip all changeSets)
./mvnw liquibase:update

# Expected output:
# "ChangeSet ... has been already applied"
```

### Production Deployment
```bash
# 1. Backup database
pg_dump -h prod-db -U admin loandb > backup_$(date +%Y%m%d).sql

# 2. Preview changes
./mvnw liquibase:status -Dspring.profiles.active=prod

# 3. Tag current state
./mvnw liquibase:tag -Dliquibase.tag=pre-deployment-$(date +%Y%m%d)

# 4. Apply migration
./mvnw liquibase:update -Dspring.profiles.active=prod

# 5. Verify
psql -h prod-db -U admin -d loandb -c "SELECT COUNT(*) FROM payments;"

# 6. If issues, rollback
./mvnw liquibase:rollback \
  -Dliquibase.rollbackTag=pre-deployment-$(date +%Y%m%d) \
  -Dspring.profiles.active=prod
```

---

## 🧪 Testing Commands

### Integration Test Setup
```bash
# 1. Create test database
docker exec -it loan-postgres-db psql -U loanapp -c "CREATE DATABASE loandb_test;"

# 2. Run migration on test DB
./mvnw liquibase:update \
  -Dspring.datasource.url=jdbc:postgresql://localhost:5433/loandb_test

# 3. Run tests
./mvnw test

# 4. Clean up
docker exec -it loan-postgres-db psql -U loanapp -c "DROP DATABASE loandb_test;"
```

### Performance Test
```bash
# 1. Create test data
./mvnw liquibase:update

# 2. Run performance test
# (measure time for large dataset migration)

# 3. Analyze
docker exec -it loan-postgres-db psql -U loanapp -d loandb -c "
  EXPLAIN ANALYZE 
  SELECT p.*, pa.* 
  FROM payments p 
  JOIN payment_allocations pa ON p.id = pa.payment_id 
  WHERE p.loan_id = 1;
"
```

---

## 🔐 Production Safety

### Pre-Production Checklist
```bash
# ✅ Test on staging
./mvnw liquibase:update -Dspring.profiles.active=staging

# ✅ Verify data consistency
# (run SQL consistency checks)

# ✅ Test rollback
./mvnw liquibase:rollback -Dliquibase.rollbackTag=pre-ledger-migration

# ✅ Re-apply
./mvnw liquibase:update

# ✅ Performance test
# (load test with production-like data)
```

### Production Execution
```bash
# ⚠️ ALWAYS backup first!
pg_dump -Fc -h prod-db -U admin loandb > backup.dump

# Run migration with production profile
./mvnw liquibase:update -Dspring.profiles.active=prod

# Monitor
tail -f logs/application.log | grep -i liquibase
```

---

## 📚 Environment-Specific Commands

### Development
```bash
# Use docker profile (default)
./mvnw spring-boot:run

# Or explicitly
./mvnw spring-boot:run -Dspring-boot.run.profiles=docker
```

### Staging
```bash
./mvnw liquibase:update -Dspring.profiles.active=staging
```

### Production
```bash
./mvnw liquibase:update -Dspring.profiles.active=prod
```

---

## 🆘 Emergency Commands

### Stuck Migration
```bash
# 1. Check lock status
docker exec -it loan-postgres-db psql -U loanapp -d loandb -c "
  SELECT * FROM databasechangeloglock;
"

# 2. Force release
./mvnw liquibase:releaseLocks

# 3. Retry
./mvnw liquibase:update
```

### Checksum Mismatch
```bash
# 1. Clear checksums
./mvnw liquibase:clearCheckSums

# 2. Update specific changeSet
UPDATE databasechangelog 
SET md5sum = NULL 
WHERE id = 'problematic-changeset-id';

# 3. Re-run
./mvnw liquibase:update
```

### Complete Reset (Dev Only!)
```bash
# ⚠️ DESTROYS ALL DATA!

# 1. Drop all
./mvnw liquibase:dropAll

# 2. Re-create schema
./mvnw liquibase:update

# Or use Docker:
docker-compose down -v
docker-compose up -d
./mvnw spring-boot:run
```

---

## 📖 Documentation Links

- [Liquibase Official Docs](https://docs.liquibase.com/)
- [Spring Boot Liquibase](https://docs.spring.io/spring-boot/docs/current/reference/html/howto.html#howto.data-initialization.migration-tool.liquibase)
- [Liquibase Maven Plugin](https://docs.liquibase.com/tools-integrations/maven/home.html)

---

## 💡 Pro Tips

1. **Always preview before executing**
   ```bash
   ./mvnw liquibase:updateSQL > preview.sql
   # Review preview.sql before running update
   ```

2. **Tag before risky operations**
   ```bash
   ./mvnw liquibase:tag -Dliquibase.tag=before-$(date +%Y%m%d-%H%M)
   ```

3. **Use contexts for environment-specific changes**
   ```yaml
   - changeSet:
       id: dev-only-data
       author: dev
       context: dev
       changes: ...
   ```

4. **Monitor execution time**
   ```bash
   time ./mvnw liquibase:update
   ```

5. **Keep changelogs in version control**
   ```bash
   git add src/main/resources/db/changelog/
   git commit -m "Add ledger migration changelogs"
   ```

---

**Quick Reference Card - Keep this handy! 🚀**


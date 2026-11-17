package com.passageai.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.passageai.repository.CountryRepository;
import com.passageai.repository.SourceSnapshotRepository;

@SpringBootTest
@Testcontainers
class FoundationDatabaseTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:0.8.0-pg16").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("passageai_test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;
    @Autowired CountryRepository countries;
    @Autowired SourceSnapshotRepository snapshots;
    @Autowired TransactionTemplate transactions;

    private static final String SNAPSHOT_ID = "00000000-0000-4000-8000-000000000004";

    @Test
    void cleanDatabaseMigratesValidatesJpaAndSeedsOnlyPendingDemo() {
        assertEquals(3, jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success", Integer.class));
        assertEquals("Bangladesh", countries.findByCountryCode("BD").orElseThrow().getName());
        assertEquals(2, countries.count());
        assertEquals(SourceSnapshot.Status.PENDING,
                snapshots.findById(UUID.fromString(SNAPSHOT_ID)).orElseThrow().getVerificationStatus());
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM source_snapshots WHERE id=?::uuid AND verification_status='APPROVED'",
                Integer.class, SNAPSHOT_ID));
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM verification_records WHERE snapshot_id=?::uuid",
                Integer.class, SNAPSHOT_ID));
        assertEquals(0, flyway.migrate().migrationsExecuted);
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM source_snapshots WHERE id=?::uuid", Integer.class, SNAPSHOT_ID));
    }

    @Test
    void uniqueKeysForeignKeysAndIndexesAreEnforced() {
        UUID user = UUID.randomUUID();
        jdbc.update("INSERT INTO users(id,email,password_hash,role) VALUES (?,'demo@test.invalid','test-hash','APPLICANT')", user);
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO users(id,email,password_hash,role) VALUES (?,'demo@test.invalid','test-hash','APPLICANT')", UUID.randomUUID()));
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO users(id,email,password_hash,role) VALUES (?,'DEMO@test.invalid','test-hash','APPLICANT')", UUID.randomUUID()));
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO applicant_profiles(id,user_id) VALUES (?,?)", UUID.randomUUID(), UUID.randomUUID()));
        jdbc.update("INSERT INTO applicant_profiles(id,user_id) VALUES (?,?)", UUID.randomUUID(), user);
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO applicant_profiles(id,user_id) VALUES (?,?)", UUID.randomUUID(), user));
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO source_snapshots(id,source_id,canonical_url,retrieved_at,content_hash) "
                        + "SELECT ?,source_id,canonical_url,retrieved_at,content_hash FROM source_snapshots WHERE id = ?::uuid",
                        UUID.randomUUID(), SNAPSHOT_ID));
        assertNotNull(jdbc.queryForObject(
                "SELECT indexname FROM pg_indexes WHERE tablename='source_snapshots' "
                        + "AND indexname='source_snapshots_status_retrieved_idx'", String.class));
    }

    @Test
    void unreviewedClaimsCannotBePromotedOrEvidenceRewritten() {
        UUID snapshot = insertPendingSnapshot();
        assertThrows(DataAccessException.class, () ->
                jdbc.update("UPDATE source_snapshots SET content_hash = ? WHERE id = ?::uuid",
                        "b".repeat(64), snapshot.toString()));
        assertThrows(DataAccessException.class, () ->
                jdbc.update("UPDATE source_snapshots SET verification_status='STALE' WHERE id=?",
                        snapshot));
        UUID reviewer = insertReviewer();
        assertThrows(DataAccessException.class, () -> transactions.executeWithoutResult(status ->
                jdbc.update("UPDATE source_snapshots SET verification_status = 'APPROVED', "
                        + "verified_at = now(), verified_by = ? WHERE id = ?::uuid",
                        reviewer, snapshot.toString())));
        assertEquals("PENDING", jdbc.queryForObject(
                "SELECT verification_status FROM source_snapshots WHERE id = ?::uuid",
                String.class, snapshot.toString()));
    }

    @Test
    void reviewDecisionIsAtomicAndAppendOnly() {
        UUID reviewer = insertReviewer();
        UUID snapshot = insertPendingSnapshot();
        UUID record = UUID.randomUUID();
        transactions.executeWithoutResult(status -> {
            jdbc.update("UPDATE source_snapshots SET verification_status='REJECTED', "
                    + "verified_at='2026-11-17T12:00:00Z', verified_by=? WHERE id=?::uuid",
                    reviewer, snapshot.toString());
            jdbc.update("INSERT INTO verification_records(id,snapshot_id,reviewer_id,decision,reason,reviewed_at) "
                    + "VALUES (?,?::uuid,?,'REJECTED','Fictional demo content cannot be verified','2026-11-17T12:00:00Z')",
                    record, snapshot.toString(), reviewer);
        });
        assertEquals("REJECTED", jdbc.queryForObject(
                "SELECT verification_status FROM source_snapshots WHERE id=?::uuid",
                String.class, snapshot.toString()));
        assertThrows(DataAccessException.class, () ->
                jdbc.update("DELETE FROM verification_records WHERE id=?", record));
        assertThrows(DataAccessException.class, () ->
                jdbc.update("UPDATE verification_records SET reason='changed' WHERE id=?", record));
        assertFalse(countries.findByCountryCode("ZZ").isPresent());
        assertTrue(jdbc.queryForObject("SELECT count(*) FROM verification_records WHERE id=?", Integer.class, record) == 1);
    }

    @Test
    void approvalRequiresAnAdminAndMatchingReviewWithinTheSameTransaction() {
        UUID applicant = UUID.randomUUID();
        jdbc.update("INSERT INTO users(id,email,password_hash,role) VALUES (?,?,'test-hash','APPLICANT')",
                applicant, applicant + "@test.invalid");
        UUID unreviewable = insertPendingSnapshot();
        assertThrows(DataAccessException.class, () -> transactions.executeWithoutResult(status -> {
            jdbc.update("UPDATE source_snapshots SET verification_status='APPROVED', "
                    + "verified_at=now(), verified_by=? WHERE id=?", applicant, unreviewable);
            jdbc.update("INSERT INTO verification_records(id,snapshot_id,reviewer_id,decision,reason,reviewed_at) "
                    + "VALUES (?,?,?,'APPROVED','Inspected by applicant',now())",
                    UUID.randomUUID(), unreviewable, applicant);
        }));
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM verification_records WHERE snapshot_id=?", Integer.class, unreviewable));

        UUID reviewer = insertReviewer();
        UUID reviewed = insertPendingSnapshot();
        transactions.executeWithoutResult(status -> {
            jdbc.update("UPDATE source_snapshots SET verification_status='APPROVED', "
                    + "verified_at=now(), verified_by=? WHERE id=?", reviewer, reviewed);
            jdbc.update("INSERT INTO verification_records(id,snapshot_id,reviewer_id,decision,reason,reviewed_at) "
                    + "VALUES (?,?,?,'APPROVED','Verified synthetic integration-test evidence',now())",
                    UUID.randomUUID(), reviewed, reviewer);
        });
        assertEquals("APPROVED", jdbc.queryForObject(
                "SELECT verification_status FROM source_snapshots WHERE id=?", String.class, reviewed));
    }

    private UUID insertReviewer() {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO users(id,email,password_hash,role) VALUES (?,?,'test-hash','ADMIN')",
                id, id + "@test.invalid");
        return id;
    }

    private UUID insertPendingSnapshot() {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO source_snapshots(id,source_id,canonical_url,retrieved_at,content_hash) "
                        + "VALUES (?,?::uuid,?,'2026-11-17T00:00:00Z',?)",
                id, "00000000-0000-4000-8000-000000000003",
                "https://passageai-demo.invalid/" + id, "a".repeat(64));
        return id;
    }
}

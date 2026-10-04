package com.mindbridge.wishmap

import com.mindbridge.wishmap.support.IntegrationTest
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

class PartyDatabaseIT : IntegrationTest() {
    @Autowired lateinit var jdbc: JdbcTemplate

    @Test
    fun `empty database uses the party baseline and enforces membership integrity`() = withSchema { schema ->
        flyway(schema).migrate()
        assertEquals(listOf("49", "50"), versions(schema))
        assertEquals("SQL_BASELINE", jdbc.queryForObject(
            "SELECT type FROM $schema.flyway_schema_history WHERE version = '49'", String::class.java))
        assertNull(jdbc.queryForObject("SELECT to_regclass('$schema.places')::text", String::class.java))

        val host = user(schema, "host", "01011112222")
        val guest = user(schema, "guest", "01033334444")
        val party = party(schema, host)
        jdbc.update("INSERT INTO $schema.party_members(party_id, user_id, status) VALUES (?, ?, 'PENDING')", party, guest)
        assertThrows(DataIntegrityViolationException::class.java) {
            jdbc.update("INSERT INTO $schema.party_members(party_id, user_id, status) VALUES (?, ?, 'APPROVED')", party, guest)
        }
        assertThrows(DataIntegrityViolationException::class.java) {
            jdbc.update("UPDATE $schema.party_members SET status = 'INVALID'")
        }
        assertThrows(DataIntegrityViolationException::class.java) {
            jdbc.update("UPDATE $schema.parties SET capacity = 1")
        }
        assertThrows(DataIntegrityViolationException::class.java) {
            jdbc.update("UPDATE $schema.parties SET latitude = 91")
        }
        assertThrows(DataIntegrityViolationException::class.java) {
            jdbc.update("UPDATE $schema.users SET phone = '123' WHERE id = ?", guest)
        }

        jdbc.update("INSERT INTO $schema.reports(reporter_id, target_type, target_id, reason) VALUES (?, 'PARTY', ?, 'SPAM')", guest, party)
        jdbc.update("INSERT INTO $schema.blocked_users(blocker_id, blocked_id) VALUES (?, ?)", guest, host)
        jdbc.update("INSERT INTO $schema.user_agreements(user_id, agreement_type) VALUES (?, 'TERMS_OF_SERVICE')", guest)
        jdbc.update("DELETE FROM $schema.users WHERE id = ?", guest)
        listOf("party_members", "reports", "blocked_users", "user_agreements").forEach { table ->
            assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM $schema.$table", Int::class.java))
        }
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM $schema.parties", Int::class.java))
    }

    @Test
    fun `existing V49 database upgrades without replaying the baseline or deleting users`() = withSchema { schema ->
        Flyway.configure().dataSource(jdbc.dataSource!!).schemas(schema).defaultSchema(schema)
            .locations("classpath:db/migration")
            .configuration(mapOf("flyway.baselineMigrationPrefix" to "DISABLED")).target("49").load().migrate()
        user(schema, "existing", "01055556666")

        assertEquals(1, flyway(schema).migrate().migrationsExecuted)
        assertEquals("50", versions(schema).last())
        assertEquals(0, jdbc.queryForObject(
            "SELECT count(*) FROM $schema.flyway_schema_history WHERE type = 'SQL_BASELINE'", Int::class.java))
        assertEquals("01055556666", jdbc.queryForObject("SELECT phone FROM $schema.users WHERE nickname = 'existing'", String::class.java))
        assertThrows(DataIntegrityViolationException::class.java) {
            jdbc.update("UPDATE $schema.users SET phone = '123'")
        }

        withSchema { fresh ->
            flyway(fresh).migrate()
            assertEquals(columns(fresh), columns(schema))
        }
    }

    @Test
    fun `reset removes old application data and rebuilding keeps provider schemas intact`() = withSchema { schema ->
        withSchema { provider ->
            jdbc.execute("CREATE TABLE $provider.provider_metadata(id INT PRIMARY KEY)")
            jdbc.update("INSERT INTO $provider.provider_metadata VALUES (1)")
            flyway(schema).migrate()
            val host = user(schema, "before_reset", "01077778888")
            party(schema, host)

            val sql = Files.readString(Path.of("ops/reset-party-db.sql")).replace("public.", "$schema.")
            jdbc.execute(sql)
            assertNull(jdbc.queryForObject("SELECT to_regclass('$schema.users')::text", String::class.java))
            assertNull(jdbc.queryForObject("SELECT to_regclass('$schema.flyway_schema_history')::text", String::class.java))

            flyway(schema).migrate()
            assertEquals(listOf("49", "50"), versions(schema))
            assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM $schema.users", Int::class.java))
            assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM $schema.parties", Int::class.java))
            assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM $provider.provider_metadata", Int::class.java))
        }
    }

    private fun flyway(schema: String): Flyway = Flyway.configure().dataSource(jdbc.dataSource!!)
        .schemas(schema).defaultSchema(schema).locations("classpath:db/migration").load()

    private fun versions(schema: String): List<String> = jdbc.queryForList(
        "SELECT version FROM $schema.flyway_schema_history WHERE success ORDER BY installed_rank", String::class.java)

    private fun columns(schema: String): List<String> = jdbc.queryForList(
        """SELECT table_name || ':' || column_name || ':' || data_type || ':' || is_nullable
           FROM information_schema.columns WHERE table_schema = ? AND table_name <> 'flyway_schema_history'
           ORDER BY table_name, column_name""", String::class.java, schema)

    private fun user(schema: String, nickname: String, phone: String): Long = jdbc.queryForObject(
        "INSERT INTO $schema.users(nickname, phone) VALUES (?, ?) RETURNING id", Long::class.java, nickname, phone)!!

    private fun party(schema: String, host: Long): Long = jdbc.queryForObject(
        """INSERT INTO $schema.parties(host_id, title, category, venue_name, venue_address, latitude, longitude, starts_at, capacity)
           VALUES (?, '같이 볼링해요', 'BOWLING', '테스트 볼링장', '서울시 관악구 테스트로 1', 37.48, 126.95, CURRENT_TIMESTAMP + INTERVAL '2 days', 2)
           RETURNING id""", Long::class.java, host)!!

    private fun withSchema(block: (String) -> Unit) {
        val schema = "party_test_" + UUID.randomUUID().toString().replace("-", "")
        jdbc.execute("CREATE SCHEMA $schema")
        try {
            block(schema)
        } finally {
            jdbc.execute("DROP SCHEMA $schema CASCADE")
        }
    }
}

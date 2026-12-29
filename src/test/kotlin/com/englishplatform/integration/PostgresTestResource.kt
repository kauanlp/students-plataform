package com.englishplatform.integration

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres

class PostgresTestResource : QuarkusTestResourceLifecycleManager {

    private var embeddedPostgres: EmbeddedPostgres? = null

    override fun start(): MutableMap<String, String> {
        val externalUrl = System.getenv("TEST_DB_JDBC_URL")?.takeIf { it.isNotBlank() }
        if (externalUrl != null) {
            return mutableMapOf(
                "quarkus.datasource.jdbc.url" to externalUrl,
                "quarkus.datasource.username" to (System.getenv("TEST_DB_USERNAME") ?: "english_platform"),
                "quarkus.datasource.password" to (System.getenv("TEST_DB_PASSWORD") ?: "test_password"),
            )
        }

        val pg = EmbeddedPostgres.builder().start()
        embeddedPostgres = pg
        return mutableMapOf(
            "quarkus.datasource.jdbc.url" to pg.getJdbcUrl("postgres", "postgres"),
            "quarkus.datasource.username" to "postgres",
            "quarkus.datasource.password" to "postgres",
        )
    }

    override fun stop() {
        embeddedPostgres?.close()
    }
}

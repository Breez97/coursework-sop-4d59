package ru.sop.notes.config

import com.zaxxer.hikari.HikariDataSource
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.sop.notes.vault.VaultClient
import java.nio.file.Files
import java.nio.file.Path

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
    name = ["app.vault.enabled"],
    havingValue = "true"
)
class VaultDataSourceConfig {

    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun dataSource(
        @Value($$"${spring.datasource.url}")
        jdbcUrl: String,

        @Value($$"${VAULT_ADDR}")
        vaultAddress: String,

        @Value($$"${VAULT_ROLE_ID}")
        roleId: String
    ): HikariDataSource {
        val secretId = Files.readString(
            Path.of("/run/secrets/notes-vault-secret-id-sop-4d59")
        ).trim()

        val client = VaultClient(vaultAddress)
        val token = client.authenticate(roleId, secretId)
        val secret = client.readSecret(token, "notes-sop-4d59")
        val dbUsername = secret["username"] as? String ?: error("Database username is missing")
        val dbPassword = secret["password"] as? String ?: error("Database password is missing")
        log.info("Database credentials retrieved from Vault")
        return HikariDataSource().apply {
            this.jdbcUrl = jdbcUrl
            username = dbUsername
            password = dbPassword
            maximumPoolSize = 3
            minimumIdle = 0
        }
    }
}
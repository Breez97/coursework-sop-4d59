package ru.sop.files.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import ru.sop.files.vault.VaultClient
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest

@Component
@ConditionalOnProperty(
    name = ["app.vault.enabled"],
    havingValue = "true"
)
class ApiKeyFilter(
    @Value($$"${VAULT_ADDR}")
    vaultAddress: String,

    @Value($$"${VAULT_ROLE_ID}")
    roleId: String
) : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(javaClass)

    private val apiKey: String

    init {
        val secretId = Files.readString(
            Path.of("/run/secrets/files-vault-secret-id-sop-4d59")
        ).trim()

        val client = VaultClient(vaultAddress)
        val token = client.authenticate(roleId, secretId)
        val secret = client.readSecret(token, "files-sop-4d59")

        apiKey = (secret["api-key"] as? String)
            ?.takeIf { it.isNotBlank() }
            ?: error("API key is missing")

        log.info("API key retrieved from Vault")
    }

    override fun shouldNotFilter(
        request: HttpServletRequest
    ): Boolean {
        val path = request.requestURI.removePrefix(request.contextPath)
        return path != "/files" && !path.startsWith("/files/")
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val providedKey = request.getHeader("X-API-Key")
        if (providedKey == null || !MessageDigest.isEqual(
                apiKey.toByteArray(),
                providedKey.toByteArray()
            )
        ) {
            log.warn("Unauthorized file access attempt")
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
            return
        }

        filterChain.doFilter(request, response)
    }
}
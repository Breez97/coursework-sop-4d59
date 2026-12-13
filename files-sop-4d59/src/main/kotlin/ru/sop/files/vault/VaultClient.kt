package ru.sop.files.vault

import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestClient

class VaultClient(address: String) {

    private val client = RestClient.builder()
        .baseUrl(address)
        .requestFactory(
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(5000)
                setReadTimeout(5000)
            }
        )
        .build()

    fun authenticate(roleId: String, secretId: String): String {
        val response = client.post()
            .uri("/v1/auth/approle-sop-4d59/login")
            .body(
                mapOf(
                    "role_id" to roleId,
                    "secret_id" to secretId
                )
            )
            .retrieve()
            .body(Map::class.java)

        val auth = response?.get("auth") as? Map<*, *>

        return auth?.get("client_token") as? String
            ?: error("Failed to authenticate in Vault")
    }

    fun readSecret(
        token: String,
        name: String
    ): Map<*, *> {
        val response = client.get()
            .uri("/v1/secret-sop-4d59/data/{name}", name)
            .header("X-Vault-Token", token)
            .retrieve()
            .body(Map::class.java)

        val data = response?.get("data") as? Map<*, *>

        return data?.get("data") as? Map<*, *>
            ?: error("Failed to read Vault secret")
    }
}
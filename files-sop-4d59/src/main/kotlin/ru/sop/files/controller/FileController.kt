package ru.sop.files.controller

import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import ru.sop.files.service.FileStorageService

@RestController
class FileController(
    private val storage: FileStorageService,

    @Value($$"${app.version}")
    private val version: String
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    private val replica = System.getenv("HOSTNAME") ?: "local"

    @ModelAttribute
    fun addHeaders(response: HttpServletResponse) {
        response.setHeader("X-Replica", replica)
        response.setHeader("X-Version", version)
    }

    @GetMapping("/files")
    fun findAll(): List<String> {
        logger.info("Reading file list")
        return storage.findAll()
    }

    @PostMapping(
        "/files",
        consumes = [MediaType.MULTIPART_FORM_DATA_VALUE]
    )
    fun upload(
        @RequestParam("file") file: MultipartFile
    ): Map<String, Any> {
        val name = storage.save(file)
        logger.info("Uploaded file name={} size={}", name, file.size)
        return mapOf(
            "name" to name,
            "size" to file.size
        )
    }

    @GetMapping("/files/{name}")
    fun download(
        @PathVariable name: String
    ): ResponseEntity<ByteArray> {
        val content = storage.read(name)
        logger.info("Downloaded file name={}", name)
        val disposition = ContentDisposition
            .attachment()
            .filename(name)
            .build()
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .body(content)
    }

    @DeleteMapping("/files/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable name: String) {
        if (!storage.delete(name)) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File not found"
            )
        }

        logger.info("Deleted file name={}", name)
    }

    @GetMapping("/info")
    fun info(): Map<String, String> =
        mapOf(
            "service" to "files-sop-4d59",
            "replica" to replica,
            "version" to version
        )
}
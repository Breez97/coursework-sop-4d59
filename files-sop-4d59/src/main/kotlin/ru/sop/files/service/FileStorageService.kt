package ru.sop.files.service

import jakarta.annotation.PostConstruct
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption

@Service
class FileStorageService(
    @Value($$"${app.storage-path}")
    storagePath: String
) {

    private val root = Path.of(storagePath)
        .toAbsolutePath()
        .normalize()

    private val allowedName = Regex("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")

    @PostConstruct
    fun init() {
        Files.createDirectories(root)
    }

    fun findAll(): List<String> =
        Files.list(root).use { paths ->
            paths
                .filter { Files.isRegularFile(it) }
                .map { it.fileName.toString() }
                .filter { allowedName.matches(it) }
                .sorted()
                .toList()
        }

    fun save(file: MultipartFile): String {
        if (file.isEmpty) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File is empty"
            )
        }

        val name = file.originalFilename.orEmpty()
        val target = resolve(name)

        val temporary = Files.createTempFile(
            root,
            ".upload-",
            ".tmp"
        )

        try {
            file.inputStream.use { input ->
                Files.copy(
                    input,
                    temporary,
                    StandardCopyOption.REPLACE_EXISTING
                )
            }

            Files.move(
                temporary,
                target,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } finally {
            Files.deleteIfExists(temporary)
        }

        return name
    }

    fun read(name: String): ByteArray =
        try {
            Files.readAllBytes(resolve(name))
        } catch (_: NoSuchFileException) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File not found"
            )
        }

    fun delete(name: String): Boolean =
        Files.deleteIfExists(resolve(name))

    private fun resolve(name: String): Path {
        if (!allowedName.matches(name)) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid file name"
            )
        }

        return root.resolve(name)
    }
}
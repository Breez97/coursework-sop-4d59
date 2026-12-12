// sop-4d59

package ru.sop.notes.controller

import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import ru.sop.notes.model.CreateNoteRequest
import ru.sop.notes.model.Note
import ru.sop.notes.repository.NoteRepository

@RestController
class NotesController(
    private val noteRepository: NoteRepository,
    @Value($$"${app.version}")
    private val version: String
) {

    private val logger = LoggerFactory.getLogger(NotesController::class.java)

    private val replica = System.getenv("HOSTNAME") ?: "local"

    @ModelAttribute
    fun addHeaders(response: HttpServletResponse) {
        response.setHeader("X-Replica", replica)
        response.setHeader("X-Version", version)
    }

    @GetMapping("/notes")
    fun findAll(): List<Note> {
        logger.info("Reading all notes")
        return noteRepository.findAll()
    }

    @GetMapping("/notes/{id}")
    fun findById(@PathVariable id: Long): Note {
        logger.info("Reading note id={}", id)
        return noteRepository.findById(id)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Note not found"
            )
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateNoteRequest): Note {
        val note = noteRepository.create(request)
        logger.info("Created note id={}", note.id)
        return note
    }

    @DeleteMapping("/notes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) {
        if (!noteRepository.delete(id)) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Note not found"
            )
        }
        logger.info("Deleted note id={}", id)
    }

    @GetMapping("/info")
    fun info(): Map<String, String> =
        mapOf(
            "service" to "notes-sop-4d59",
            "replica" to replica,
            "version" to version
        )

}
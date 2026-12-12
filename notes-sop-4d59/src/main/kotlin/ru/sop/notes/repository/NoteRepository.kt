// sop-4d59

package ru.sop.notes.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import ru.sop.notes.model.CreateNoteRequest
import ru.sop.notes.model.Note

@Repository
class NoteRepository(
    private val jdbcTemplate: JdbcTemplate
) {

    private val rowMapper = RowMapper { rs, _ ->
        Note(
            id = rs.getLong("id"),
            title = rs.getString("title"),
            content = rs.getString("content")
        )
    }

    fun findAll(): List<Note> =
        jdbcTemplate.query(
            """
                SELECT id, title, content
                FROM notes_sop_4d59
                ORDER BY id
            """.trimIndent(),
            rowMapper
        )

    fun findById(id: Long): Note? =
        jdbcTemplate.query(
            """
                SELECT id, title, content
                FROM notes_sop_4d59
                WHERE id = ?
            """.trimIndent(),
            rowMapper,
            id
        ).firstOrNull()

    fun create(request: CreateNoteRequest): Note =
        jdbcTemplate.queryForObject(
            """
                INSERT INTO notes_sop_4d59 (title, content)
                VALUES (?, ?)
                RETURNING id, title, content
            """.trimIndent(),
            rowMapper,
            request.title,
            request.content
        )

    fun delete(id: Long): Boolean =
        jdbcTemplate.update(
            "DELETE FROM notes_sop_4d59 WHERE id = ?",
            id
        ) > 0

}
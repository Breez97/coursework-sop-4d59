// sop-4d59

package ru.sop.notes.model

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateNoteRequest(

    @field:NotBlank
    @field:Size(max = 255)
    val title: String,

    @field:NotBlank
    @field:Size(max = 1000)
    val content: String,

)
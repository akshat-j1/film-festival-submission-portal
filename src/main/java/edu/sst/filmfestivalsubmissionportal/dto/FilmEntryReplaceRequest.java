package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record FilmEntryReplaceRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 255)
        String title,

        @Size(max = 2000)
        String synopsis,

        List<String> tags,

        @NotNull(message = "Owner ID is required")
        Long ownerId
) {
}

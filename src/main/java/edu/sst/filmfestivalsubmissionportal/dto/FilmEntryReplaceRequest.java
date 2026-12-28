package edu.sst.filmfestivalsubmissionportal.dto;

import edu.sst.filmfestivalsubmissionportal.validation.TrimmedLength;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record FilmEntryReplaceRequest(
        @NotBlank(message = "Title is required")
        @TrimmedLength(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
        String title,

        @NotBlank(message = "Synopsis is required")
        @TrimmedLength(min = 5, max = 1000, message = "Synopsis must be between 5 and 1000 characters after trimming")
        String synopsis,

        @NotNull(message = "Tags array is required")
        @Size(max = 10, message = "Tags must contain at most 10 items")
        List<
                @NotBlank(message = "Tag must not be blank")
                @TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
                String> tags,

        @NotNull(message = "Owner ID is required")
        @Positive(message = "Owner ID must be a positive integer")
        Long ownerId
) {
}

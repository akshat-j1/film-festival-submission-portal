package edu.sst.filmfestivalsubmissionportal.dto;

import edu.sst.filmfestivalsubmissionportal.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record FilmmakerProfileReplaceRequest(
        @NotBlank(message = "Name is required")
        @TrimmedLength(min = 2, max = 100, message = "Name must be between 2 and 100 characters after trimming")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 254, message = "Email must be at most 254 characters")
        String email,

        @NotBlank(message = "Bio is required")
        @TrimmedLength(min = 5, max = 1000, message = "Bio must be between 5 and 1000 characters after trimming")
        String bio,

        @NotNull(message = "Tags array is required")
        @Size(max = 10, message = "Tags must contain at most 10 items")
        List<
                @NotBlank(message = "Tag must not be blank")
                @TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
                String> tags
) {
}

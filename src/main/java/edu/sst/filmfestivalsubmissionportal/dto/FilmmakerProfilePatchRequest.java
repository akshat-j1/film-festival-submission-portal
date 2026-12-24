package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import java.util.List;

public record FilmmakerProfilePatchRequest(
        @Size(max = 255)
        String name,

        @Email(message = "Email must be valid")
        @Size(max = 255)
        String email,

        @Size(max = 1000)
        String bio,

        List<String> tags
) {
}

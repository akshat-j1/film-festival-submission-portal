package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public record FilmEntryPatchRequest(
        @Size(max = 255)
        String title,

        @Size(max = 2000)
        String synopsis,

        List<String> tags,

        Long ownerId
) {
}

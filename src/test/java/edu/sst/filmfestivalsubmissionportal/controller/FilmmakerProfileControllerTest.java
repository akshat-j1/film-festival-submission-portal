package edu.sst.filmfestivalsubmissionportal.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.exception.DuplicateFilmmakerProfileEmailException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.GlobalExceptionHandler;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
import edu.sst.filmfestivalsubmissionportal.service.FilmmakerProfileService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FilmmakerProfileController.class)
@Import(GlobalExceptionHandler.class)
class FilmmakerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilmmakerProfileService profileService;

    private static final FilmmakerProfileResponse SAMPLE_PROFILE = new FilmmakerProfileResponse(
            1L,
            "Mira Sen",
            "mira@example.test",
            "Independent documentary filmmaker",
            List.of("documentary")
    );

    @Test
    void createValidProfileReturns201() throws Exception {
        when(profileService.create(any())).thenReturn(SAMPLE_PROFILE);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  Mira Sen  ",
                                  "email": "mira@example.test",
                                  "bio": "  Independent documentary filmmaker  ",
                                  "tags": ["documentary"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Mira Sen"));
    }

    @Test
    void createAcceptsTrimmedBoundaryLengthsAndEmptyTags() throws Exception {
        when(profileService.create(any())).thenReturn(SAMPLE_PROFILE);
        String name100 = "  " + "a".repeat(100) + "  ";
        String bio1000 = "  " + "b".repeat(1000) + "  ";
        String tag40 = "  " + "t".repeat(40) + "  ";

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "mira@example.test",
                                  "bio": "%s",
                                  "tags": ["%s"]
                                }
                                """.formatted(name100, bio1000, tag40)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  ab  ",
                                  "email": "mira@example.test",
                                  "bio": "  12345  ",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void createRejectsInvalidFieldsWithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  a  ",
                                  "email": "not-an-email",
                                  "bio": "  1234  ",
                                  "tags": ["   "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists())
                .andExpect(jsonPath("$.errors['tags[0]']").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    void createRejectsMissingTagsOver10TagsNullTagAndTooLongValues() throws Exception {
        String tooLongEmail = "a".repeat(245) + "@example.com";
        String tooLongName = "n".repeat(101);
        String tooLongBio = "b".repeat(1001);
        String tooLongTag = "t".repeat(41);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "bio": "%s"
                                }
                                """.formatted(tooLongName, tooLongEmail, tooLongBio)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists())
                .andExpect(jsonPath("$.errors.tags").exists());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "mira@example.test",
                                  "bio": "Valid bio text",
                                  "tags": ["1","2","3","4","5","6","7","8","9","10","11"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").exists());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "mira@example.test",
                                  "bio": "Valid bio text",
                                  "tags": [null, "%s"]
                                }
                                """.formatted(tooLongTag)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['tags[0]']").exists())
                .andExpect(jsonPath("$.errors['tags[1]']").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    void replaceValidAndInvalid() throws Exception {
        when(profileService.replace(eq(1L), any())).thenReturn(SAMPLE_PROFILE);

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "mira@example.test",
                                  "bio": "Updated bio text",
                                  "tags": ["documentary"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "x",
                                  "email": "",
                                  "bio": "no",
                                  "tags": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists())
                .andExpect(jsonPath("$.errors.tags").exists());
    }

    @Test
    void patchRejectsExplicitNullsAndAllowsOmittedEmptyObjectAndEmptyTags() throws Exception {
        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "email": null,
                                  "bio": null,
                                  "tags": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists())
                .andExpect(jsonPath("$.errors.tags").exists());

        verifyNoInteractions(profileService);

        when(profileService.patch(eq(1L), any())).thenReturn(SAMPLE_PROFILE);

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "tags": [] }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<FilmmakerProfilePatchRequest> captor = ArgumentCaptor.forClass(FilmmakerProfilePatchRequest.class);
        verify(profileService, org.mockito.Mockito.times(2)).patch(eq(1L), captor.capture());

        FilmmakerProfilePatchRequest emptyPatch = captor.getAllValues().get(0);
        org.assertj.core.api.Assertions.assertThat(emptyPatch.hasName()).isFalse();
        org.assertj.core.api.Assertions.assertThat(emptyPatch.hasEmail()).isFalse();
        org.assertj.core.api.Assertions.assertThat(emptyPatch.hasBio()).isFalse();
        org.assertj.core.api.Assertions.assertThat(emptyPatch.hasTags()).isFalse();

        FilmmakerProfilePatchRequest clearTagsPatch = captor.getAllValues().get(1);
        org.assertj.core.api.Assertions.assertThat(clearTagsPatch.hasTags()).isTrue();
        org.assertj.core.api.Assertions.assertThat(clearTagsPatch.tags()).isEmpty();
        org.assertj.core.api.Assertions.assertThat(clearTagsPatch.hasName()).isFalse();
    }

    @Test
    void patchRejectsBlankEmailAndShortTrimmedFields() throws Exception {
        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " a ",
                                  "email": "   ",
                                  "bio": " hi "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    void findAllAndSearchByTagUsePaginationDefaultsAndBounds() throws Exception {
        FilmmakerProfilePageResponse page = new FilmmakerProfilePageResponse(
                List.of(SAMPLE_PROFILE), 0, 10, 1L, 1, true, true);
        when(profileService.findAll(0, 10)).thenReturn(page);
        when(profileService.searchByTag("documentary", 0, 10)).thenReturn(page);

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/search").param("tag", "documentary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1));
    }

    @Test
    void rejectsInvalidPathPagingAndTagParameters() throws Exception {
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles/-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/profiles").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/profiles").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "t".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        verifyNoInteractions(profileService);
    }

    @Test
    void mapsCustomAndFrameworkErrorsAndCatchAllSafely() throws Exception {
        when(profileService.findById(99L))
                .thenThrow(new FilmmakerProfileNotFoundException("Filmmaker profile not found: 99"));
        mockMvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/profiles/99"))
                .andExpect(jsonPath("$.errors").isEmpty());

        when(profileService.create(any()))
                .thenThrow(new DuplicateFilmmakerProfileEmailException("Contact email already in use: mira@example.test"));
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "mira@example.test",
                                  "bio": "Valid bio text",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors").isEmpty());

        when(profileService.findById(2L))
                .thenThrow(new InvalidRequestException("Invalid state"));
        mockMvc.perform(get("/api/profiles/2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid state"))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        when(profileService.findById(3L))
                .thenThrow(new RuntimeException("Simulated database crash"));
        mockMvc.perform(get("/api/profiles/3"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles/3"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}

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

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.exception.FilmEntryNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.GlobalExceptionHandler;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FilmEntryController.class)
@Import(GlobalExceptionHandler.class)
class FilmEntryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilmEntryService entryService;

    private static final FilmEntryResponse SAMPLE_ENTRY = new FilmEntryResponse(
            1L,
            "Night Market",
            "Short documentary about an evening market",
            List.of("documentary"),
            1L
    );

    @Test
    void createValidListingReturns201() throws Exception {
        when(entryService.create(any())).thenReturn(SAMPLE_ENTRY);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "  Night Market  ",
                                  "synopsis": "  Short documentary about an evening market  ",
                                  "tags": ["documentary"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createAndReplaceRejectInvalidFields() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": " a ",
                                  "synopsis": "1234",
                                  "tags": null,
                                  "ownerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.synopsis").exists())
                .andExpect(jsonPath("$.errors.tags").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(put("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "synopsis": "%s",
                                  "tags": ["%s"],
                                  "ownerId": -5
                                }
                                """.formatted("t".repeat(101), "s".repeat(1001), "g".repeat(41))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.synopsis").exists())
                .andExpect(jsonPath("$.errors['tags[0]']").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        verifyNoInteractions(entryService);
    }

    @Test
    void patchRejectsExplicitNullsAndAllowsEmptyObjectAndClearTags() throws Exception {
        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": null,
                                  "synopsis": null,
                                  "tags": null,
                                  "ownerId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.synopsis").exists())
                .andExpect(jsonPath("$.errors.tags").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        verifyNoInteractions(entryService);

        when(entryService.patch(eq(1L), any())).thenReturn(SAMPLE_ENTRY);

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/listings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "tags": [] }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<FilmEntryPatchRequest> captor = ArgumentCaptor.forClass(FilmEntryPatchRequest.class);
        verify(entryService, org.mockito.Mockito.times(2)).patch(eq(1L), captor.capture());

        org.assertj.core.api.Assertions.assertThat(captor.getAllValues().get(0).hasTitle()).isFalse();
        org.assertj.core.api.Assertions.assertThat(captor.getAllValues().get(0).hasOwnerId()).isFalse();
        org.assertj.core.api.Assertions.assertThat(captor.getAllValues().get(1).hasTags()).isTrue();
        org.assertj.core.api.Assertions.assertThat(captor.getAllValues().get(1).tags()).isEmpty();
    }

    @Test
    void allThreePaginatedListingRoutesReturnPageResponse() throws Exception {
        FilmEntryPageResponse page = new FilmEntryPageResponse(
                List.of(SAMPLE_ENTRY), 0, 10, 1L, 1, true, true);
        FilmEntryPageResponse emptyPage = new FilmEntryPageResponse(
                List.of(), 2, 10, 0L, 0, true, true);

        when(entryService.findAll(0, 10)).thenReturn(page);
        when(entryService.searchByTag("documentary", 2, 10)).thenReturn(emptyPage);
        when(entryService.findByOwnerId(1L, 0, 10)).thenReturn(page);

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Night Market"))
                .andExpect(jsonPath("$.totalPages").value(1));

        mockMvc.perform(get("/api/listings/search")
                        .param("tag", "documentary")
                        .param("page", "2")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ownerId").value(1));
    }

    @Test
    void rejectsInvalidParametersAndMapsNotFoundAndFrameworkErrors() throws Exception {
        mockMvc.perform(get("/api/listings/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/listings/by-owner/-2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings/by-owner/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/listings").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());

        verifyNoInteractions(entryService);

        when(entryService.findByOwnerId(999L, 0, 10))
                .thenThrow(new FilmmakerProfileNotFoundException("Filmmaker profile not found: 999"));
        mockMvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        when(entryService.findById(999L))
                .thenThrow(new FilmEntryNotFoundException("Film entry not found: 999"));
        mockMvc.perform(get("/api/listings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/listings/1"))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("bad"))
                .andExpect(status().isUnsupportedMediaType());

        when(entryService.findById(5L))
                .thenThrow(new RuntimeException("Unexpected failure"));
        mockMvc.perform(get("/api/listings/5"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}

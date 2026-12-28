package edu.sst.filmfestivalsubmissionportal.controller;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import edu.sst.filmfestivalsubmissionportal.validation.TrimmedLength;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
@Validated
public class FilmEntryController {

    private final FilmEntryService entryService;

    public FilmEntryController(FilmEntryService entryService) {
        this.entryService = entryService;
    }

    @PostMapping
    public ResponseEntity<FilmEntryResponse> create(
            @Valid @RequestBody FilmEntryCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entryService.create(request));
    }

    @GetMapping
    public ResponseEntity<FilmEntryPageResponse> findAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be between 1 and 100")
            @Max(value = 100, message = "Size must be between 1 and 100") int size) {
        return ResponseEntity.ok(entryService.findAll(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FilmEntryResponse> findById(
            @PathVariable @Positive(message = "ID must be a positive integer") Long id) {
        return ResponseEntity.ok(entryService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FilmEntryResponse> replace(
            @PathVariable @Positive(message = "ID must be a positive integer") Long id,
            @Valid @RequestBody FilmEntryReplaceRequest request) {
        return ResponseEntity.ok(entryService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<FilmEntryResponse> patch(
            @PathVariable @Positive(message = "ID must be a positive integer") Long id,
            @Valid @RequestBody FilmEntryPatchRequest request) {
        return ResponseEntity.ok(entryService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<FilmEntryPageResponse> searchByTag(
            @RequestParam
            @NotBlank(message = "Tag is required")
            @TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String tag,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be between 1 and 100")
            @Max(value = 100, message = "Size must be between 1 and 100") int size) {
        return ResponseEntity.ok(entryService.searchByTag(tag, page, size));
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<FilmEntryPageResponse> findByOwnerId(
            @PathVariable @Positive(message = "Owner ID must be a positive integer") Long ownerId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be between 1 and 100")
            @Max(value = 100, message = "Size must be between 1 and 100") int size) {
        return ResponseEntity.ok(entryService.findByOwnerId(ownerId, page, size));
    }
}

package edu.sst.filmfestivalsubmissionportal.controller;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmmakerProfileService;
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
@RequestMapping("/api/profiles")
@Validated
public class FilmmakerProfileController {

    private final FilmmakerProfileService profileService;

    public FilmmakerProfileController(FilmmakerProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<FilmmakerProfileResponse> create(
            @Valid @RequestBody FilmmakerProfileCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(profileService.create(request));
    }

    @GetMapping
    public ResponseEntity<FilmmakerProfilePageResponse> findAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be between 1 and 100")
            @Max(value = 100, message = "Size must be between 1 and 100") int size) {
        return ResponseEntity.ok(profileService.findAll(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FilmmakerProfileResponse> findById(
            @PathVariable @Positive(message = "ID must be a positive integer") Long id) {
        return ResponseEntity.ok(profileService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FilmmakerProfileResponse> replace(
            @PathVariable @Positive(message = "ID must be a positive integer") Long id,
            @Valid @RequestBody FilmmakerProfileReplaceRequest request) {
        return ResponseEntity.ok(profileService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<FilmmakerProfileResponse> patch(
            @PathVariable @Positive(message = "ID must be a positive integer") Long id,
            @Valid @RequestBody FilmmakerProfilePatchRequest request) {
        return ResponseEntity.ok(profileService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<FilmmakerProfilePageResponse> searchByTag(
            @RequestParam
            @NotBlank(message = "Tag is required")
            @TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String tag,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be between 1 and 100")
            @Max(value = 100, message = "Size must be between 1 and 100") int size) {
        return ResponseEntity.ok(profileService.searchByTag(tag, page, size));
    }
}

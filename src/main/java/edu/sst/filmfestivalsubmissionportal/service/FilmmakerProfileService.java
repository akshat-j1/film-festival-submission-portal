package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FilmmakerProfileService {

    private final FilmmakerProfileRepository profileRepository;

    public FilmmakerProfileService(FilmmakerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        String email = request.email().trim();
        ensureEmailAvailable(email, null);

        FilmmakerProfile profile = new FilmmakerProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio() == null ? null : request.bio().trim());
        profile.setTags(normalizeTags(request.tags()));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        FilmmakerProfile profile = getProfileOrThrow(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setBio(request.bio() == null ? null : request.bio().trim());
        profile.setTags(normalizeTags(request.tags()));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        FilmmakerProfile profile = getProfileOrThrow(id);

        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
            }
            profile.setName(request.name().trim());
        }

        if (request.email() != null) {
            if (request.email().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email must not be blank");
            }
            String email = request.email().trim();
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }

        if (request.bio() != null) {
            profile.setBio(request.bio().trim());
        }

        if (request.tags() != null) {
            profile.setTags(normalizeTags(request.tags()));
        }

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag query parameter must not be blank");
        }
        return profileRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    private FilmmakerProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentProfileId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Contact email already in use: " + email);
            }
        });
    }

    private Set<String> normalizeTags(List<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        if (tags == null) {
            return normalized;
        }
        for (String tag : tags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not contain null or blank values");
            }
            normalized.add(tag.trim());
        }
        return normalized;
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        return new FilmmakerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                new ArrayList<>(profile.getTags())
        );
    }
}

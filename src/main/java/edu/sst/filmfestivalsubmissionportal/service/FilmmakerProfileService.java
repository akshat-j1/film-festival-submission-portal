package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.exception.DuplicateFilmmakerProfileEmailException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FilmmakerProfileService {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final int MIN_BIO_LENGTH = 5;
    private static final int MAX_BIO_LENGTH = 1000;
    private static final int MAX_TAGS = 10;
    private static final int MIN_TAG_LENGTH = 1;
    private static final int MAX_TAG_LENGTH = 40;
    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 100;

    private final FilmmakerProfileRepository profileRepository;

    public FilmmakerProfileService(FilmmakerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String name = validateTrimmedText(request.name(), "Name", MIN_NAME_LENGTH, MAX_NAME_LENGTH);
        String email = validateEmail(request.email());
        String bio = validateTrimmedText(request.bio(), "Bio", MIN_BIO_LENGTH, MAX_BIO_LENGTH);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, null);

        FilmmakerProfile profile = new FilmmakerProfile();
        profile.setName(name);
        profile.setEmail(email);
        profile.setBio(bio);
        profile.setTags(tags);

        return toResponse(saveOrTranslateDuplicateEmail(profile, email));
    }

    @Transactional(readOnly = true)
    public FilmmakerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(profileRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public FilmmakerProfileResponse findById(Long id) {
        validatePositiveId(id, "Profile ID");
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        validatePositiveId(id, "Profile ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String name = validateTrimmedText(request.name(), "Name", MIN_NAME_LENGTH, MAX_NAME_LENGTH);
        String email = validateEmail(request.email());
        String bio = validateTrimmedText(request.bio(), "Bio", MIN_BIO_LENGTH, MAX_BIO_LENGTH);
        Set<String> tags = normalizeTags(request.tags());

        FilmmakerProfile profile = getProfileOrThrow(id);
        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setBio(bio);
        profile.setTags(tags);

        return toResponse(saveOrTranslateDuplicateEmail(profile, email));
    }

    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        validatePositiveId(id, "Profile ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Map<String, String> explicitNulls = request.explicitNullErrors();
        if (!explicitNulls.isEmpty()) {
            throw new InvalidRequestException(String.join("; ", explicitNulls.values()));
        }

        FilmmakerProfile profile = getProfileOrThrow(id);

        if (!request.hasName() && !request.hasEmail() && !request.hasBio() && !request.hasTags()) {
            return toResponse(profile);
        }

        String updatedName = request.hasName()
                ? validateTrimmedText(request.name(), "Name", MIN_NAME_LENGTH, MAX_NAME_LENGTH)
                : null;
        String updatedEmail = request.hasEmail()
                ? validateEmail(request.email())
                : null;
        String updatedBio = request.hasBio()
                ? validateTrimmedText(request.bio(), "Bio", MIN_BIO_LENGTH, MAX_BIO_LENGTH)
                : null;
        Set<String> updatedTags = request.hasTags()
                ? normalizeTags(request.tags())
                : null;

        if (updatedEmail != null) {
            ensureEmailAvailable(updatedEmail, id);
        }

        if (updatedName != null) {
            profile.setName(updatedName);
        }
        if (updatedEmail != null) {
            profile.setEmail(updatedEmail);
        }
        if (updatedBio != null) {
            profile.setBio(updatedBio);
        }
        if (updatedTags != null) {
            profile.setTags(updatedTags);
        }

        return toResponse(saveOrTranslateDuplicateEmail(profile, profile.getEmail()));
    }

    @Transactional(readOnly = true)
    public FilmmakerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = validateTrimmedText(tag, "Tag", MIN_TAG_LENGTH, MAX_TAG_LENGTH);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(profileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private FilmmakerProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new FilmmakerProfileNotFoundException(
                        "Filmmaker profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentProfileId)) {
                throw new DuplicateFilmmakerProfileEmailException(
                        "Contact email already in use: " + email);
            }
        });
    }

    private FilmmakerProfile saveOrTranslateDuplicateEmail(FilmmakerProfile profile, String email) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateFilmmakerProfileEmailException(
                    "Contact email already in use: " + email);
        }
    }

    private void validatePositiveId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(label + " must be a positive integer");
        }
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be 0 or greater");
        }
        if (size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Size must be between " + MIN_PAGE_SIZE + " and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private String validateTrimmedText(String value, String label, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(label + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidRequestException(
                    label + " must be between " + min + " and " + max + " characters after trimming");
        }
        return trimmed;
    }

    private String validateEmail(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("Email must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_EMAIL_LENGTH) {
            throw new InvalidRequestException("Email must be at most " + MAX_EMAIL_LENGTH + " characters");
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> tags) {
        if (tags == null) {
            throw new InvalidRequestException("Tags array is required");
        }
        if (tags.size() > MAX_TAGS) {
            throw new InvalidRequestException("Tags must contain at most " + MAX_TAGS + " items");
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            normalized.add(validateTrimmedText(tag, "Tag", MIN_TAG_LENGTH, MAX_TAG_LENGTH));
        }
        return normalized;
    }

    private FilmmakerProfilePageResponse toPageResponse(Page<FilmmakerProfile> result) {
        boolean noMatches = result.getTotalElements() == 0;
        return new FilmmakerProfilePageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                noMatches ? 0 : result.getTotalPages(),
                noMatches || result.isFirst(),
                noMatches || result.isLast()
        );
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

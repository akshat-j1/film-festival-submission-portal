package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.exception.FilmEntryNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FilmEntryService {

    private static final int MIN_TITLE_LENGTH = 2;
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MIN_SYNOPSIS_LENGTH = 5;
    private static final int MAX_SYNOPSIS_LENGTH = 1000;
    private static final int MAX_TAGS = 10;
    private static final int MIN_TAG_LENGTH = 1;
    private static final int MAX_TAG_LENGTH = 40;
    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_PAGE_SIZE = 100;

    private final FilmEntryRepository entryRepository;
    private final FilmmakerProfileRepository profileRepository;

    public FilmEntryService(
            FilmEntryRepository entryRepository,
            FilmmakerProfileRepository profileRepository) {
        this.entryRepository = entryRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String title = validateTrimmedText(request.title(), "Title", MIN_TITLE_LENGTH, MAX_TITLE_LENGTH);
        String synopsis = validateTrimmedText(request.synopsis(), "Synopsis", MIN_SYNOPSIS_LENGTH, MAX_SYNOPSIS_LENGTH);
        Set<String> tags = normalizeTags(request.tags());
        validatePositiveId(request.ownerId(), "Owner ID");

        FilmmakerProfile owner = getOwnerOrThrow(request.ownerId());

        FilmEntry entry = new FilmEntry();
        entry.setTitle(title);
        entry.setSynopsis(synopsis);
        entry.setTags(tags);
        entry.setOwner(owner);

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public FilmEntryPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(entryRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public FilmEntryResponse findById(Long id) {
        validatePositiveId(id, "Listing ID");
        return toResponse(getEntryOrThrow(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        validatePositiveId(id, "Listing ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String title = validateTrimmedText(request.title(), "Title", MIN_TITLE_LENGTH, MAX_TITLE_LENGTH);
        String synopsis = validateTrimmedText(request.synopsis(), "Synopsis", MIN_SYNOPSIS_LENGTH, MAX_SYNOPSIS_LENGTH);
        Set<String> tags = normalizeTags(request.tags());
        validatePositiveId(request.ownerId(), "Owner ID");

        FilmEntry entry = getEntryOrThrow(id);
        FilmmakerProfile owner = getOwnerOrThrow(request.ownerId());

        entry.setTitle(title);
        entry.setSynopsis(synopsis);
        entry.setTags(tags);
        entry.setOwner(owner);

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        validatePositiveId(id, "Listing ID");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Map<String, String> explicitNulls = request.explicitNullErrors();
        if (!explicitNulls.isEmpty()) {
            throw new InvalidRequestException(String.join("; ", explicitNulls.values()));
        }

        FilmEntry entry = getEntryOrThrow(id);

        if (!request.hasTitle() && !request.hasSynopsis() && !request.hasTags() && !request.hasOwnerId()) {
            return toResponse(entry);
        }

        String updatedTitle = request.hasTitle()
                ? validateTrimmedText(request.title(), "Title", MIN_TITLE_LENGTH, MAX_TITLE_LENGTH)
                : null;
        String updatedSynopsis = request.hasSynopsis()
                ? validateTrimmedText(request.synopsis(), "Synopsis", MIN_SYNOPSIS_LENGTH, MAX_SYNOPSIS_LENGTH)
                : null;
        Set<String> updatedTags = request.hasTags()
                ? normalizeTags(request.tags())
                : null;
        FilmmakerProfile updatedOwner = null;
        if (request.hasOwnerId()) {
            validatePositiveId(request.ownerId(), "Owner ID");
            updatedOwner = getOwnerOrThrow(request.ownerId());
        }

        if (updatedTitle != null) {
            entry.setTitle(updatedTitle);
        }
        if (updatedSynopsis != null) {
            entry.setSynopsis(updatedSynopsis);
        }
        if (updatedTags != null) {
            entry.setTags(updatedTags);
        }
        if (updatedOwner != null) {
            entry.setOwner(updatedOwner);
        }

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public FilmEntryPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = validateTrimmedText(tag, "Tag", MIN_TAG_LENGTH, MAX_TAG_LENGTH);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(entryRepository.findDistinctByTag(normalizedTag, pageable));
    }

    @Transactional(readOnly = true)
    public FilmEntryPageResponse findByOwnerId(Long ownerId, int page, int size) {
        validatePositiveId(ownerId, "Owner ID");
        Pageable pageable = buildPageable(page, size);
        if (!profileRepository.existsById(ownerId)) {
            throw new FilmmakerProfileNotFoundException("Filmmaker profile not found: " + ownerId);
        }
        return toPageResponse(entryRepository.findByOwner_Id(ownerId, pageable));
    }

    private FilmEntry getEntryOrThrow(Long id) {
        return entryRepository.findById(id)
                .orElseThrow(() -> new FilmEntryNotFoundException("Film entry not found: " + id));
    }

    private FilmmakerProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new FilmmakerProfileNotFoundException("Owner profile not found: " + ownerId));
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

    private FilmEntryPageResponse toPageResponse(Page<FilmEntry> result) {
        boolean noMatches = result.getTotalElements() == 0;
        return new FilmEntryPageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                noMatches ? 0 : result.getTotalPages(),
                noMatches || result.isFirst(),
                noMatches || result.isLast()
        );
    }

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(
                entry.getId(),
                entry.getTitle(),
                entry.getSynopsis(),
                new ArrayList<>(entry.getTags()),
                entry.getOwner().getId()
        );
    }
}

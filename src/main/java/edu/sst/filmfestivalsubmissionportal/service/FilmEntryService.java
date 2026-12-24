package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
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
public class FilmEntryService {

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
        FilmmakerProfile owner = getOwnerOrThrow(request.ownerId());

        FilmEntry entry = new FilmEntry();
        entry.setTitle(request.title().trim());
        entry.setSynopsis(request.synopsis() == null ? null : request.synopsis().trim());
        entry.setTags(normalizeTags(request.tags()));
        entry.setOwner(owner);

        return toResponse(entryRepository.save(entry));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findAll() {
        return entryRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmEntryResponse findById(Long id) {
        return toResponse(getEntryOrThrow(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        FilmEntry entry = getEntryOrThrow(id);
        FilmmakerProfile owner = getOwnerOrThrow(request.ownerId());

        entry.setTitle(request.title().trim());
        entry.setSynopsis(request.synopsis() == null ? null : request.synopsis().trim());
        entry.setTags(normalizeTags(request.tags()));
        entry.setOwner(owner);

        return toResponse(entryRepository.save(entry));
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        FilmEntry entry = getEntryOrThrow(id);

        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be blank");
            }
            entry.setTitle(request.title().trim());
        }

        if (request.synopsis() != null) {
            entry.setSynopsis(request.synopsis().trim());
        }

        if (request.tags() != null) {
            entry.setTags(normalizeTags(request.tags()));
        }

        if (request.ownerId() != null) {
            entry.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        return toResponse(entryRepository.save(entry));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag query parameter must not be blank");
        }
        return entryRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + ownerId);
        }
        return entryRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private FilmEntry getEntryOrThrow(Long id) {
        return entryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Film entry not found: " + id));
    }

    private FilmmakerProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owner profile not found: " + ownerId));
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

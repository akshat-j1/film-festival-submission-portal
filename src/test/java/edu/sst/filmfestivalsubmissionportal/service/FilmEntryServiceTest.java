package edu.sst.filmfestivalsubmissionportal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.exception.FilmEntryNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class FilmEntryServiceTest {

    @Mock
    private FilmEntryRepository entryRepository;

    @Mock
    private FilmmakerProfileRepository profileRepository;

    @InjectMocks
    private FilmEntryService entryService;

    private FilmmakerProfile owner(Long id) {
        FilmmakerProfile profile = new FilmmakerProfile();
        setId(FilmmakerProfile.class, profile, id);
        return profile;
    }

    private FilmEntry existingEntry(Long id, String title, String synopsis, Set<String> tags, FilmmakerProfile owner) {
        FilmEntry entry = new FilmEntry();
        setId(FilmEntry.class, entry, id);
        entry.setTitle(title);
        entry.setSynopsis(synopsis);
        entry.setTags(tags);
        entry.setOwner(owner);
        return entry;
    }

    private void setId(Class<?> type, Object target, Long id) {
        try {
            Field idField = type.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(target, id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    @Test
    void createTrimsFieldsAndVerifiesOwner() {
        FilmmakerProfile owner = owner(1L);
        when(profileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(entryRepository.saveAndFlush(any(FilmEntry.class))).thenAnswer(inv -> {
            FilmEntry saved = inv.getArgument(0);
            setId(FilmEntry.class, saved, 10L);
            return saved;
        });

        FilmEntryResponse response = entryService.create(new FilmEntryCreateRequest(
                "  Night Market  ",
                "  Short documentary film  ",
                List.of("  documentary  "),
                1L
        ));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Night Market");
        assertThat(response.synopsis()).isEqualTo("Short documentary film");
        assertThat(response.tags()).containsExactly("documentary");
        assertThat(response.ownerId()).isEqualTo(1L);
    }

    @Test
    void patchNoOpClearsTagsAndProtectsEntityOnFailure() {
        FilmmakerProfile owner = owner(1L);
        FilmEntry entry = existingEntry(1L, "Night Market", "Evening market story", Set.of("short"), owner);
        when(entryRepository.findById(1L)).thenReturn(Optional.of(entry));

        FilmEntryResponse noop = entryService.patch(1L, new FilmEntryPatchRequest());
        assertThat(noop.title()).isEqualTo("Night Market");
        verify(entryRepository, never()).saveAndFlush(any());

        FilmEntryPatchRequest failingPatch = new FilmEntryPatchRequest();
        failingPatch.setTitle("New Title");
        failingPatch.setOwnerId(999L);
        when(profileRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> entryService.patch(1L, failingPatch))
                .isInstanceOf(FilmmakerProfileNotFoundException.class);
        assertThat(entry.getTitle()).isEqualTo("Night Market");
        assertThat(entry.getOwner().getId()).isEqualTo(1L);
        verify(entryRepository, never()).saveAndFlush(any());

        FilmEntryPatchRequest clearTags = new FilmEntryPatchRequest();
        clearTags.setTags(List.of());
        when(entryRepository.saveAndFlush(entry)).thenReturn(entry);

        FilmEntryResponse cleared = entryService.patch(1L, clearTags);
        assertThat(cleared.tags()).isEmpty();
    }

    @Test
    void findByOwnerIdReturns404WhenOwnerDoesNotExist() {
        when(profileRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> entryService.findByOwnerId(999L, 0, 10))
                .isInstanceOf(FilmmakerProfileNotFoundException.class);
        verify(entryRepository, never()).findByOwner_Id(any(), any());
    }

    @Test
    void findByOwnerIdAndSearchPaginateSortedByIdAsc() {
        FilmmakerProfile owner = owner(1L);
        FilmEntry entry = existingEntry(1L, "Night Market", "Evening market story", Set.of("documentary"), owner);
        Pageable pageRequest = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        Page<FilmEntry> page = new PageImpl<>(List.of(entry), pageRequest, 1);

        when(profileRepository.existsById(1L)).thenReturn(true);
        when(entryRepository.findByOwner_Id(eq(1L), any(Pageable.class))).thenReturn(page);

        FilmEntryPageResponse ownerResponse = entryService.findByOwnerId(1L, 0, 10);
        assertThat(ownerResponse.content()).hasSize(1);
        assertThat(ownerResponse.first()).isTrue();
        assertThat(ownerResponse.last()).isTrue();

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(entryRepository).findByOwner_Id(eq(1L), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "id"));

        Page<FilmEntry> emptyOutOfRange = new PageImpl<>(
                List.of(), PageRequest.of(2, 10, Sort.by(Sort.Direction.ASC, "id")), 0);
        when(entryRepository.findDistinctByTag(eq("documentary"), any(Pageable.class)))
                .thenReturn(emptyOutOfRange);

        FilmEntryPageResponse searchResponse = entryService.searchByTag("  documentary  ", 2, 10);
        assertThat(searchResponse.totalPages()).isZero();
        assertThat(searchResponse.first()).isTrue();
        assertThat(searchResponse.last()).isTrue();
    }

    @Test
    void invalidArgumentsAndMissingEntryThrowExpectedExceptions() {
        assertThatThrownBy(() -> entryService.findById(-1L)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> entryService.findAll(0, 0)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> entryService.searchByTag("t".repeat(41), 0, 10))
                .isInstanceOf(InvalidRequestException.class);

        when(entryRepository.findById(77L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> entryService.findById(77L))
                .isInstanceOf(FilmEntryNotFoundException.class);
    }
}

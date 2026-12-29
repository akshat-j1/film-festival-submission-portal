package edu.sst.filmfestivalsubmissionportal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePageResponse;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.exception.DuplicateFilmmakerProfileEmailException;
import edu.sst.filmfestivalsubmissionportal.exception.FilmmakerProfileNotFoundException;
import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class FilmmakerProfileServiceTest {

    @Mock
    private FilmmakerProfileRepository profileRepository;

    @InjectMocks
    private FilmmakerProfileService profileService;

    private FilmmakerProfile existingProfile(Long id, String name, String email, String bio, Set<String> tags) {
        FilmmakerProfile profile = new FilmmakerProfile();
        setId(profile, id);
        profile.setName(name);
        profile.setEmail(email);
        profile.setBio(bio);
        profile.setTags(tags);
        return profile;
    }

    private void setId(FilmmakerProfile profile, Long id) {
        try {
            Field idField = FilmmakerProfile.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(profile, id);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    @Test
    void createTrimsValuesAndSaves() {
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.empty());
        when(profileRepository.saveAndFlush(any(FilmmakerProfile.class))).thenAnswer(inv -> {
            FilmmakerProfile saved = inv.getArgument(0);
            setId(saved, 1L);
            return saved;
        });

        FilmmakerProfileResponse response = profileService.create(new FilmmakerProfileCreateRequest(
                "  Mira Sen  ",
                "  mira@example.test  ",
                "  Independent filmmaker  ",
                List.of("  documentary  ", "short")
        ));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Mira Sen");
        assertThat(response.email()).isEqualTo("mira@example.test");
        assertThat(response.bio()).isEqualTo("Independent filmmaker");
        assertThat(response.tags()).containsExactly("documentary", "short");
    }

    @Test
    void createTranslatesDataIntegrityViolationToDuplicateEmailException() {
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.empty());
        when(profileRepository.saveAndFlush(any(FilmmakerProfile.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint violation"));

        assertThatThrownBy(() -> profileService.create(new FilmmakerProfileCreateRequest(
                "Mira Sen", "mira@example.test", "Independent filmmaker", List.of())))
                .isInstanceOf(DuplicateFilmmakerProfileEmailException.class);
    }

    @Test
    void patchEmptyObjectIsNoOpAndClearsTagsWithEmptyArray() {
        FilmmakerProfile profile = existingProfile(
                1L, "Mira Sen", "mira@example.test", "Independent filmmaker", Set.of("documentary"));
        when(profileRepository.findById(1L)).thenReturn(Optional.of(profile));

        FilmmakerProfileResponse noop = profileService.patch(1L, new FilmmakerProfilePatchRequest());
        assertThat(noop.name()).isEqualTo("Mira Sen");
        verify(profileRepository, never()).saveAndFlush(any());

        FilmmakerProfilePatchRequest clearTags = new FilmmakerProfilePatchRequest();
        clearTags.setTags(List.of());
        when(profileRepository.saveAndFlush(profile)).thenReturn(profile);

        FilmmakerProfileResponse cleared = profileService.patch(1L, clearTags);
        assertThat(cleared.tags()).isEmpty();
        assertThat(cleared.bio()).isEqualTo("Independent filmmaker");
    }

    @Test
    void failedPatchLeavesStoredEntityUnchanged() {
        FilmmakerProfile profile = existingProfile(
                1L, "Mira Sen", "mira@example.test", "Independent filmmaker", Set.of("documentary"));
        when(profileRepository.findById(1L)).thenReturn(Optional.of(profile));

        FilmmakerProfilePatchRequest invalidPatch = new FilmmakerProfilePatchRequest();
        invalidPatch.setName("Updated Name");
        invalidPatch.setBio("no");

        assertThatThrownBy(() -> profileService.patch(1L, invalidPatch))
                .isInstanceOf(InvalidRequestException.class);

        assertThat(profile.getName()).isEqualTo("Mira Sen");
        assertThat(profile.getBio()).isEqualTo("Independent filmmaker");
        verify(profileRepository, never()).saveAndFlush(any());
    }

    @Test
    void patchExplicitNullThrowsInvalidRequestWithoutLookupMutation() {
        FilmmakerProfilePatchRequest request = new FilmmakerProfilePatchRequest();
        request.setBio(null);

        assertThatThrownBy(() -> profileService.patch(1L, request))
                .isInstanceOf(InvalidRequestException.class);
        verify(profileRepository, never()).saveAndFlush(any());
    }

    @Test
    void findAllAndSearchSortByIdAscAndHandleEmptyAndOutOfRangePages() {
        Pageable outOfRangeEmptyRequest = PageRequest.of(3, 10, Sort.by(Sort.Direction.ASC, "id"));
        Page<FilmmakerProfile> emptyPage = new PageImpl<>(List.of(), outOfRangeEmptyRequest, 0);
        when(profileRepository.findAll(any(Pageable.class))).thenReturn(emptyPage);

        FilmmakerProfilePageResponse emptyResponse = profileService.findAll(3, 10);
        assertThat(emptyResponse.content()).isEmpty();
        assertThat(emptyResponse.totalElements()).isZero();
        assertThat(emptyResponse.totalPages()).isZero();
        assertThat(emptyResponse.first()).isTrue();
        assertThat(emptyResponse.last()).isTrue();

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(profileRepository).findAll(pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "id"));

        Pageable outOfRangeWithMatchesRequest = PageRequest.of(5, 1, Sort.by(Sort.Direction.ASC, "id"));
        Page<FilmmakerProfile> outOfRangeWithMatches = new PageImpl<>(List.of(), outOfRangeWithMatchesRequest, 2);
        when(profileRepository.findDistinctByTag(eq("documentary"), any(Pageable.class)))
                .thenReturn(outOfRangeWithMatches);

        FilmmakerProfilePageResponse searchResponse = profileService.searchByTag("  documentary  ", 5, 1);
        assertThat(searchResponse.content()).isEmpty();
        assertThat(searchResponse.totalElements()).isEqualTo(2);
        assertThat(searchResponse.totalPages()).isEqualTo(2);
        assertThat(searchResponse.first()).isFalse();
        assertThat(searchResponse.last()).isTrue();
    }

    @Test
    void invalidArgumentsAndMissingProfileThrowExpectedExceptions() {
        assertThatThrownBy(() -> profileService.findById(0L)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> profileService.findAll(-1, 10)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> profileService.findAll(0, 101)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> profileService.searchByTag("   ", 0, 10)).isInstanceOf(InvalidRequestException.class);

        when(profileRepository.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> profileService.findById(42L))
                .isInstanceOf(FilmmakerProfileNotFoundException.class);
    }
}

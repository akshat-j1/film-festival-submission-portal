package edu.sst.filmfestivalsubmissionportal.repository;

import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FilmEntryRepository extends JpaRepository<FilmEntry, Long> {

    @Query("SELECT DISTINCT e FROM FilmEntry e JOIN e.tags t WHERE LOWER(t) = LOWER(:tag)")
    List<FilmEntry> findDistinctByTag(@Param("tag") String tag);

    @Query(
            value = "SELECT DISTINCT e FROM FilmEntry e JOIN e.tags t WHERE LOWER(t) = LOWER(:tag)",
            countQuery = "SELECT COUNT(DISTINCT e) FROM FilmEntry e JOIN e.tags t WHERE LOWER(t) = LOWER(:tag)"
    )
    Page<FilmEntry> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    List<FilmEntry> findByOwner_Id(Long ownerId);

    Page<FilmEntry> findByOwner_Id(Long ownerId, Pageable pageable);
}

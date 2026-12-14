package com.bluestaq.notes.note;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {
    Page<Note> findAllByTeamId(String teamId, Pageable pageable);

    Optional<Note> findByTeamIdAndId(String teamId, Long id);
}

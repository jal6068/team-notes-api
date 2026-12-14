package com.bluestaq.notes.note;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NoteService {
    private final NoteRepository noteRepository;

    public NoteService(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    public NoteResponse create(String teamId, NoteRequest request) {
        return NoteResponse.from(noteRepository.save(new Note(teamId, request.title(), request.content())));
    }

    @Transactional(readOnly = true)
    public NotePageResponse list(String teamId, int page, int size) {
        Sort sort = Sort.by(Sort.Direction.DESC, "updatedAt").and(Sort.by(Sort.Direction.DESC, "id"));
        Page<Note> notes = noteRepository.findAllByTeamId(teamId, PageRequest.of(page, size, sort));
        return NotePageResponse.from(notes);
    }

    @Transactional(readOnly = true)
    public NoteResponse get(String teamId, Long id) {
        return NoteResponse.from(findNote(teamId, id));
    }

    public NoteResponse replace(String teamId, Long id, NoteRequest request) {
        Note note = findNote(teamId, id);
        note.replace(request.title(), request.content());
        return NoteResponse.from(noteRepository.save(note));
    }

    public void delete(String teamId, Long id) {
        noteRepository.delete(findNote(teamId, id));
    }

    private Note findNote(String teamId, Long id) {
        return noteRepository.findByTeamIdAndId(teamId, id).orElseThrow(() -> new NoteNotFoundException(id));
    }
}

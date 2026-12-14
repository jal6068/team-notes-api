package com.bluestaq.notes.note;

import org.springframework.data.domain.Page;

import java.util.List;

public record NotePageResponse(
        List<NoteResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    static NotePageResponse from(Page<Note> notes) {
        return new NotePageResponse(
                notes.getContent().stream().map(NoteResponse::from).toList(),
                notes.getNumber(),
                notes.getSize(),
                notes.getTotalElements(),
                notes.getTotalPages()
        );
    }
}

package com.bluestaq.notes.note;

public class NoteNotFoundException extends RuntimeException {
    public NoteNotFoundException(Long id) {
        super("Note " + id + " was not found.");
    }
}

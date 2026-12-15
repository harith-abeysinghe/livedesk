package com.harithabeysinghe.livedesk.exception;

/** An action that the resource's current state does not allow, e.g. approving a draft that was already sent. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}

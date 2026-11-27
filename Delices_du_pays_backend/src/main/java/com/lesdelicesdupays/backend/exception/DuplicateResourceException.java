package com.lesdelicesdupays.backend.exception;

/**
 * Valeur déjà utilisée alors qu'elle doit être unique (409).
 */
public class DuplicateResourceException extends ApiException {

    public DuplicateResourceException(String message) {
        super(ErrorCode.DUPLICATE_RESOURCE, message);
    }
}
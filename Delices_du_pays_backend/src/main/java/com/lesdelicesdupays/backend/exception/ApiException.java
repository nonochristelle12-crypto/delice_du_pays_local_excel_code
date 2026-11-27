package com.lesdelicesdupays.backend.exception;

/**
 * Exception de base de l'application : porte un code d'erreur et un message lisible.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode; // code qui détermine le statut HTTP de la réponse

    public ApiException(ErrorCode errorCode, String message) {
        super(message); // le message est transmis à RuntimeException
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
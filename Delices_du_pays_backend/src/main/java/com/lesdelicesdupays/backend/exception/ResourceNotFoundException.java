package com.lesdelicesdupays.backend.exception;

/**
 * Élément introuvable (404). Exemple : throw new ResourceNotFoundException("Plat", id);
 */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String resourceName, Object id) {
        super(ErrorCode.RESOURCE_NOT_FOUND, resourceName + " introuvable (identifiant : " + id + ").");
    }
}
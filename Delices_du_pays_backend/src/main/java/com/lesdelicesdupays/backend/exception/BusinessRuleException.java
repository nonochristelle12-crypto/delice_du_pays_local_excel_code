package com.lesdelicesdupays.backend.exception;

/**
 * Règle métier non respectée. Exemple :
 * throw new BusinessRuleException(ErrorCode.DISH_UNAVAILABLE, "Le plat « Ndolé » est indisponible.");
 */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
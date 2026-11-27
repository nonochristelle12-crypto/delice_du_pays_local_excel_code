package com.lesdelicesdupays.backend.exception;

import com.lesdelicesdupays.backend.enums.OrderStatus;

/**
 * Changement de statut de commande interdit (409).
 */
public class InvalidOrderTransitionException extends ApiException {

    public InvalidOrderTransitionException(OrderStatus from, OrderStatus to) {
        super(ErrorCode.INVALID_ORDER_TRANSITION,
                "Une commande au statut " + from + " ne peut pas passer au statut " + to + ".");
    }
}
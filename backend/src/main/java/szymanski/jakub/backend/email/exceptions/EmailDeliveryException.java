package szymanski.jakub.backend.email.exceptions;

import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.ACTIVATION_EMAIL_DELIVERY_FAILED;

public class EmailDeliveryException extends RuntimeException {

    public EmailDeliveryException(Throwable cause) {
        super(ACTIVATION_EMAIL_DELIVERY_FAILED.getClientMessage(), cause);
    }
}
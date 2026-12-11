package szymanski.jakub.backend.common.exceptionhandler;

import jakarta.mail.MessagingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import szymanski.jakub.backend.email.exceptions.EmailDeliveryException;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.*;

/**
 * Application exception handler.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailDeliveryException.class)
    public ResponseEntity<ExceptionResponse> handleException(EmailDeliveryException exc) {
        log.error(ACTIVATION_EMAIL_DELIVERY_FAILED.getDescription(), exc);
        return ResponseEntity.status(ACTIVATION_EMAIL_DELIVERY_FAILED.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(ACTIVATION_EMAIL_DELIVERY_FAILED.getCode())
                        .businessErrorDescription(ACTIVATION_EMAIL_DELIVERY_FAILED.getDescription())
                        .error(ACTIVATION_EMAIL_DELIVERY_FAILED.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link LockedException}
     *
     * @param exc   {@link LockedException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ExceptionResponse> handleException(LockedException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(ACCOUNT_LOCKED.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(ACCOUNT_LOCKED.getCode())
                        .businessErrorDescription(ACCOUNT_LOCKED.getDescription())
                        .error(ACCOUNT_LOCKED.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link DisabledException}
     *
     * @param exc   {@link DisabledException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ExceptionResponse> handleException(DisabledException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(ACCOUNT_DISABLED.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(ACCOUNT_DISABLED.getCode())
                        .businessErrorDescription(ACCOUNT_DISABLED.getDescription())
                        .error(ACCOUNT_DISABLED.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link BadCredentialsException}
     *
     * @param exc   {@link BadCredentialsException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ExceptionResponse> handleException(BadCredentialsException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(BAD_CREDENTIALS.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(BAD_CREDENTIALS.getCode())
                        .businessErrorDescription(BAD_CREDENTIALS.getDescription())
                        .error(BAD_CREDENTIALS.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link MessagingException}
     *
     * @param exc   {@link MessagingException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(MessagingException.class)
    public ResponseEntity<ExceptionResponse> handleException(MessagingException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(UNEXPECTED_ERROR.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(UNEXPECTED_ERROR.getCode())
                        .businessErrorDescription(UNEXPECTED_ERROR.getDescription())
                        .error(UNEXPECTED_ERROR.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link MethodArgumentNotValidException}
     *
     * @param exc   {@link MethodArgumentNotValidException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExceptionResponse> handleException(MethodArgumentNotValidException exc) {
        log.error(exc.getMessage(), exc);
        Set<String> errors = new HashSet<>();
        exc.getBindingResult().getAllErrors().forEach(error -> {
            var errorMessage = error.getDefaultMessage();
            errors.add(errorMessage);
        });

        return ResponseEntity.status(BAD_REQUEST).body(
          ExceptionResponse.builder()
                  .validationErrors(errors)
                  .build()
        );
    }

    /**
     * Handler for malformed or unreadable JSON request bodies.
     *
     * @param exc   {@link HttpMessageNotReadableException} instance
     * @return      {@link ResponseEntity} containing a bad request response
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ExceptionResponse> handleException(HttpMessageNotReadableException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(MALFORMED_REQUEST_BODY.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(MALFORMED_REQUEST_BODY.getCode())
                        .businessErrorDescription(MALFORMED_REQUEST_BODY.getDescription())
                        .error(MALFORMED_REQUEST_BODY.getClientMessage())
                        .build()
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ExceptionResponse> handleException(HttpMediaTypeNotSupportedException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(UNSUPPORTED_REQUEST_MEDIA_TYPE.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode())
                        .businessErrorDescription(UNSUPPORTED_REQUEST_MEDIA_TYPE.getDescription())
                        .error(UNSUPPORTED_REQUEST_MEDIA_TYPE.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link ApplicationException}
     *
     * @param exc   {@link ApplicationException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<ExceptionResponse> handleException(ApplicationException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(exc.getErrorCode().getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(exc.getErrorCode().getCode())
                        .businessErrorDescription(exc.getErrorCode().getDescription())
                        .error(exc.getErrorCode().getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link MissingServletRequestParameterException}
     *
     * @param exc   {@link MissingServletRequestParameterException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ExceptionResponse> handleException(MissingServletRequestParameterException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(MISSING_REQUEST_PARAMETER.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(MISSING_REQUEST_PARAMETER.getCode())
                        .businessErrorDescription(MISSING_REQUEST_PARAMETER.getDescription())
                        .error(MISSING_REQUEST_PARAMETER.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link MissingServletRequestPartException}
     *
     * @param exc   {@link MissingServletRequestPartException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ExceptionResponse> handleException(MissingServletRequestPartException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(MISSING_REQUEST_PART.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(MISSING_REQUEST_PART.getCode())
                        .businessErrorDescription(MISSING_REQUEST_PART.getDescription())
                        .error(MISSING_REQUEST_PART.getClientMessage())
                        .build()
        );
    }

    /**
     * Handler for {@link MethodArgumentTypeMismatchException}
     *
     * @param exc   {@link MethodArgumentTypeMismatchException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ExceptionResponse> handleException(MethodArgumentTypeMismatchException exc) {
        log.error(exc.getMessage(), exc);
        return ResponseEntity.status(INVALID_PARAMETER_TYPE.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(INVALID_PARAMETER_TYPE.getCode())
                        .businessErrorDescription(INVALID_PARAMETER_TYPE.getDescription())
                        .error(INVALID_PARAMETER_TYPE.getClientMessage().formatted(exc.getName()))
                        .build()
        );
    }

    /**
     * Handler for {@link HandlerMethodValidationException}
     *
     * @param exc   {@link HandlerMethodValidationException} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ExceptionResponse> handleException(HandlerMethodValidationException exc) {
        log.error(exc.getMessage(), exc);
        Set<String> errors = exc.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return ResponseEntity.status(BAD_REQUEST).body(
                ExceptionResponse.builder()
                        .validationErrors(errors)
                        .build()
        );
    }

    /**
     * Default exception handler.
     *
     * @param exc   {@link Exception} instance
     * @return      {@link ResponseEntity} containing {@link ExceptionResponse response}
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionResponse> handleException(Exception exc) {
        log.error("Unexpected exception", exc);
        return ResponseEntity.status(UNEXPECTED_ERROR.getHttpStatus()).body(
                ExceptionResponse.builder()
                        .businessErrorCode(UNEXPECTED_ERROR.getCode())
                        .businessErrorDescription(UNEXPECTED_ERROR.getDescription())
                        .error(UNEXPECTED_ERROR.getClientMessage())
                        .build()
        );
    }
}

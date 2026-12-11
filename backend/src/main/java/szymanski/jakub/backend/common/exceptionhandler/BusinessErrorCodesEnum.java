package szymanski.jakub.backend.common.exceptionhandler;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import static org.springframework.http.HttpStatus.*;

/**
 * API error codes are 4 digits, all start with "1", and the second digit identifies the domain: <br>
 * 0 - commons <br>
 * 1 - authentication <br>
 * 2 - files <br>
 * 3 - emails <br>
 * 4 - roles <br>
 * 5 - users <br>
 * 6 - recipes <br>
 * 7 - ingredients <br>
 * 8 - recipeIngredient <br>
 * The last two digits identify the specific error
 */
@Getter
public enum BusinessErrorCodesEnum {

    NO_CODE(1000, NOT_IMPLEMENTED, "No code"),
    UNEXPECTED_ERROR(1001, INTERNAL_SERVER_ERROR, "Internal server error", "An unexpected error occurred"),
    UNSUPPORTED_REQUEST_MEDIA_TYPE(1002, UNSUPPORTED_MEDIA_TYPE, "Unsupported media type",
            "The request content type is not supported."),
    MISSING_REQUEST_PARAMETER(1003, BAD_REQUEST, "Check if all parameters are provided",
            "A required request parameter is missing."),
    MISSING_REQUEST_PART(1004, BAD_REQUEST, "Check if all request parts are provided",
            "A required request part is missing."),
    MALFORMED_REQUEST_BODY(1005, BAD_REQUEST, "Malformed request body",
            "Request body is missing or malformed"),
    INVALID_PARAMETER_TYPE(1006, BAD_REQUEST, "Wrong parameter type provided",
            "Invalid value for parameter '%s'."),

    INCORRECT_CURRENT_PASSWORD(1100, BAD_REQUEST, "Current password is incorrect"),
    NEW_PASSWORD_DOES_NOT_MATCH(1101, BAD_REQUEST, "The new password does not match"),
    BAD_CREDENTIALS(1102, FORBIDDEN, "Credentials are incorrect"),
    TOKEN_EXPIRED(1103, GONE, "Activation token has expired"),
    TOKEN_NOT_FOUND(1104, NOT_FOUND, "Activation token not found"),
    ACCOUNT_LOCKED(1105, FORBIDDEN, "User account is locked"),
    ACCOUNT_DISABLED(1106, FORBIDDEN, "User account is disabled"),

    FILE_NOT_UPLOADED(1200, INTERNAL_SERVER_ERROR, "Error when uploading file"),
    FILE_NOT_FOUND(1204, NOT_FOUND, "File not found"),

    ACTIVATION_EMAIL_DELIVERY_FAILED(1300, SERVICE_UNAVAILABLE,
            "Account activation email could not be sent",
            "The account activation email could not be sent. Please try again later."),

    ROLE_NOT_FOUND(1404, NOT_FOUND, "User role not found"),

    USER_NOT_FOUND(1504, NOT_FOUND, "User not found"),

    RECIPE_NOT_FOUND(1604, NOT_FOUND, "Recipe not found"),

    INGREDIENT_NOT_FOUND(1704, NOT_FOUND, "Ingredient not found"),

    RECIPE_INGREDIENT_NOT_FOUND(1804, NOT_FOUND, "Recipe ingredient not found")
    ;

    private final int code;
    private final HttpStatus httpStatus;
    private final String description;
    private final String clientMessage;

    BusinessErrorCodesEnum(int code, HttpStatus httpStatus, String description) {
        this(code, httpStatus, description, description);
    }

    BusinessErrorCodesEnum(int code, HttpStatus httpStatus, String description, String clientMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.description = description;
        this.clientMessage = clientMessage;
    }
}

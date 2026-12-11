package szymanski.jakub.backend.common.exceptionhandler;

import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import szymanski.jakub.backend.auth.exceptions.TokenExpiredException;
import szymanski.jakub.backend.auth.exceptions.TokenNotFoundException;
import szymanski.jakub.backend.fileupload.exceptions.FileUploadException;
import szymanski.jakub.backend.fileupload.exceptions.UploadedFileNotFoundException;
import szymanski.jakub.backend.ingredient.exceptions.IngredientNotFoundException;
import szymanski.jakub.backend.recipe.exceptions.RecipeNotFoundException;
import szymanski.jakub.backend.recipeingredients.exceptions.RecipeIngredientNotFoundException;
import szymanski.jakub.backend.role.exceptions.RoleNotFoundException;
import szymanski.jakub.backend.user.exceptions.UserNotFoundException;

@RestController
@Profile("test")
@RequestMapping("test/exceptions")
public class ExceptionThrowingController {

    @GetMapping("/bad-credentials")
    void throwBadCredentials(@RequestParam String message) {
        throw new BadCredentialsException(message);
    }

    @GetMapping("/disabled")
    void throwDisabled(@RequestParam String message) {
        throw new DisabledException(message);
    }

    @GetMapping("/locked")
    void throwLocked(@RequestParam String message) {
        throw new LockedException(message);
    }

    @GetMapping("/messaging")
    void throwMessaging(@RequestParam String message) throws MessagingException {
        throw new MessagingException(message);
    }

    @GetMapping("/application")
    void throwApplication(@RequestParam String message) {
        throw new ApplicationException(BusinessErrorCodesEnum.NO_CODE, message);
    }

    @GetMapping("/token-expired")
    void throwTokenExpired(@RequestParam String message) {
        throw new TokenExpiredException(message);
    }

    @GetMapping("/token-not-found")
    void throwTokenNotFound(@RequestParam String message) {
        throw new TokenNotFoundException(message);
    }

    @GetMapping("/file-upload")
    void throwFileUpload(@RequestParam String message) {
        throw new FileUploadException(message);
    }

    @GetMapping("/file-not-found")
    void throwFileNotFound(@RequestParam String message) {
        throw new UploadedFileNotFoundException(message);
    }

    @GetMapping("/ingredient-not-found")
    void throwIngredientNotFound(@RequestParam String message) {
        throw new IngredientNotFoundException(message);
    }

    @GetMapping("/recipe-not-found")
    void throwRecipeNotFound(@RequestParam String message) {
        throw new RecipeNotFoundException(message);
    }

    @GetMapping("/recipe-ingredient-not-found")
    void throwRecipeIngredientNotFound(@RequestParam String message) {
        throw new RecipeIngredientNotFoundException(message);
    }

    @GetMapping("/role-not-found")
    void throwRoleNotFound(@RequestParam String message) {
        throw new RoleNotFoundException(message);
    }

    @GetMapping("/user-not-found")
    void throwUserNotFound(@RequestParam String message) {
        throw new UserNotFoundException(message);
    }

    @GetMapping("/unexpected")
    void throwUnexpected(@RequestParam String message) throws Exception {
        throw new Exception(message);
    }

    @PostMapping("/validation")
    void validateRequest(@Valid @RequestBody ValidationRequest request) {
    }

    @PostMapping("/malformed-json")
    void readRequest(@RequestBody ValidationRequest request) {
    }

    @GetMapping("/missing-parameter")
    void requireParameter(@RequestParam String required) {
    }

    @GetMapping("/type-mismatch")
    void requireInteger(@RequestParam int value) {
    }

    @GetMapping("/method-validation")
    void validateParameter(@RequestParam @Min(value = 1, message = "Value must be at least 1") int value) {
    }

    private record ValidationRequest(
            @NotBlank(message = "Name is required") String name,
            @NotBlank(message = "Email is required") String email
    ) {
    }
}

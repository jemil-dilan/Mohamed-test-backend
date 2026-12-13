package com.mohamed.ordermanagement.common.exception;

import com.mohamed.ordermanagement.common.response.ApiErrorResponse;
import com.mohamed.ordermanagement.controller.UserController;
import com.mohamed.ordermanagement.dto.request.SignupDTO;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request =
            new MockHttpServletRequest("POST", "/users/signup");

    @Test
    void shouldMapBusinessExceptionToItsStatusAndMessage() {
        ResponseEntity<ApiErrorResponse> response = handler.handleBusinessException(
                new EmailAlreadyExistsException(),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().error()).isEqualTo("CONFLICT");
        assertThat(response.getBody().message()).isEqualTo("Email is already registered");
        assertThat(response.getBody().path()).isEqualTo("/users/signup");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void shouldMapFirstFieldErrorToBadRequest() throws Exception {
        Method method = UserController.class.getDeclaredMethod("signup", SignupDTO.class);
        MethodParameter parameter = new MethodParameter(method, 0);

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new SignupDTO(null, null, null), "signupDTO");
        bindingResult.addError(new FieldError("signupDTO", "email", "Email is required"));

        ResponseEntity<ApiErrorResponse> response = handler.handleValidationException(
                new MethodArgumentNotValidException(parameter, bindingResult),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Email is required");
    }

    @Test
    void shouldFallBackToDefaultMessageWhenNoFieldErrors() throws Exception {
        Method method = UserController.class.getDeclaredMethod("signup", SignupDTO.class);
        MethodParameter parameter = new MethodParameter(method, 0);

        ResponseEntity<ApiErrorResponse> response = handler.handleValidationException(
                new MethodArgumentNotValidException(
                        parameter,
                        new BeanPropertyBindingResult(new SignupDTO(null, null, null), "signupDTO")
                ),
                request
        );

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Validation failed");
    }

    @Test
    void shouldMapUnreadableBodyToBadRequest() {
        ResponseEntity<ApiErrorResponse> response = handler.handleUnreadableBody(
                new HttpMessageNotReadableException("malformed", new MockHttpInputMessage(new byte[0])),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Request body is missing or malformed");
    }

    @Test
    void shouldMapMethodNotSupportedToMethodNotAllowed() {
        ResponseEntity<ApiErrorResponse> response = handler.handleMethodNotSupported(
                new HttpRequestMethodNotSupportedException("PUT"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
                .isEqualTo("Request method is not supported for this endpoint");
    }

    @Test
    void shouldMapMissingResourceToNotFound() {
        ResponseEntity<ApiErrorResponse> response = handler.handleNoResourceFound(
                new NoResourceFoundException(HttpMethod.GET, "/unknown", "No static resource /unknown"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Resource not found");
    }

    @Test
    void shouldMapUnexpectedExceptionToInternalServerErrorWithoutLeakingDetails() {
        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpectedException(
                new IllegalStateException("secret internal detail"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Unexpected server error");
    }
}

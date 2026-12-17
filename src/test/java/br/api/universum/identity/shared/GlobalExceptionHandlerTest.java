package br.api.universum.identity.shared;

import br.api.universum.identity.shared.exception.ApiException;
import br.api.universum.identity.shared.exception.EmailAlreadyInUseException;
import br.api.universum.identity.shared.exception.InvalidCredentialsException;
import br.api.universum.identity.shared.exception.InvalidRefreshTokenException;
import br.api.universum.identity.shared.exception.InvalidSortException;
import br.api.universum.identity.shared.exception.UserBlockedException;
import br.api.universum.identity.shared.exception.UserNotFoundException;
import br.api.universum.identity.user.User;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.MethodParameter;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.core.TypeInformation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    static Stream<Arguments> apiExceptions() {
        return Stream.of(
                Arguments.of(new UserNotFoundException(), HttpStatus.NOT_FOUND),
                Arguments.of(new EmailAlreadyInUseException(), HttpStatus.CONFLICT),
                Arguments.of(new InvalidCredentialsException(), HttpStatus.UNAUTHORIZED),
                Arguments.of(new InvalidRefreshTokenException(), HttpStatus.UNAUTHORIZED),
                Arguments.of(new UserBlockedException(), HttpStatus.LOCKED),
                Arguments.of(new InvalidSortException("password", List.of("name")), HttpStatus.BAD_REQUEST)
        );
    }

    @ParameterizedTest
    @MethodSource("apiExceptions")
    void shouldMapApiExceptionToItsOwnStatusAndMessage(ApiException ex, HttpStatus expected) {
        ProblemDetail problem = handler.handleApi(ex);

        assertThat(problem.getStatus()).isEqualTo(expected.value());
        assertThat(problem.getDetail()).isEqualTo(ex.getMessage());
    }

    @Test
    void shouldMapIllegalArgumentToBadRequest() {
        ProblemDetail problem = handler.handleIllegalArgument(new IllegalArgumentException("Name is required."));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Name is required.");
    }

    @Test
    void shouldListInvalidFieldsOnValidationError() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Invalid email."));
        MethodParameter parameter = new MethodParameter(Object.class.getMethod("toString"), -1);

        ProblemDetail problem = handler.handleValidation(new MethodArgumentNotValidException(parameter, bindingResult));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getProperties()).containsEntry("errors", Map.of("email", "Invalid email."));
    }

    @Test
    void shouldMapUnreadableMessageToBadRequestWithoutLeakingParserDetails() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "JSON parse error: Unexpected character at com.fasterxml.jackson.core.JsonParser",
                new MockHttpInputMessage(new byte[0]));

        ProblemDetail problem = handler.handleUnreadableMessage(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Missing or malformed request body.");
    }

    @Test
    void shouldMapTypeMismatchToBadRequestNamingTheParameter() throws Exception {
        MethodParameter parameter = new MethodParameter(Long.class.getMethod("valueOf", String.class), 0);
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", parameter, new NumberFormatException("For input string: \"abc\""));

        ProblemDetail problem = handler.handleTypeMismatch(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Parameter 'id' has an invalid value.");
    }

    @Test
    void shouldMapUnknownPropertyToBadRequestNamingTheProperty() {
        PropertyReferenceException ex = new PropertyReferenceException(
                "string", TypeInformation.of(User.class), List.of());

        ProblemDetail problem = handler.handleUnknownProperty(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Unknown property 'string'.");
    }

    @Test
    void shouldHideInternalDetailsOnUnexpectedError(CapturedOutput output) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/identity/api/v1/auth/login");
        request.setQueryString("password=do-not-log-query");
        request.setContent("do-not-log-body".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        ProblemDetail problem = handler.handleUnexpected(
                new IllegalStateException("database failure", new IllegalStateException("missing column")), request);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getDetail()).isEqualTo("Internal server error.");
        assertThat(output.getOut()).contains("POST /identity/api/v1/auth/login", "Caused by:", "missing column")
                .doesNotContain("do-not-log-query", "do-not-log-body");
    }
}

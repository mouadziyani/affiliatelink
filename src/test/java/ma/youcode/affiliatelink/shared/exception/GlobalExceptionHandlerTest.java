package ma.youcode.affiliatelink.shared.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;

// toutes les erreurs ont le même format : ProblemDetail avec status, detail et instance
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");

    private void assertProblem(ResponseEntity<ProblemDetail> response, HttpStatus status) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody().getStatus()).isEqualTo(status.value());
        assertThat(response.getBody().getInstance()).hasToString("/api/test");
    }

    @Test
    void notFound_returns404() {
        assertProblem(handler.handleNotFound(new ResourceNotFoundException("Offer not found"), request), HttpStatus.NOT_FOUND);
    }

    @Test
    void conflict_returns409WithMessage() {
        ResponseEntity<ProblemDetail> response = handler.handleConflict(new ConflictException("Email is already in use"), request);

        assertProblem(response, HttpStatus.CONFLICT);
        assertThat(response.getBody().getDetail()).isEqualTo("Email is already in use");
    }

    @Test
    void unauthenticated_returns401() {
        assertProblem(handler.handleUnauthorized(new BadCredentialsException("Bad credentials"), request), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void forbidden_returns403WithoutDetails() {
        ResponseEntity<ProblemDetail> response = handler.handleForbidden(new AccessDeniedException("Not your campaign"), request);

        assertProblem(response, HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getDetail()).isEqualTo("Access denied");
    }

    @Test
    void tooManyRequests_returns429WithRetryAfter() {
        ResponseEntity<ProblemDetail> response =
                handler.handleTooManyRequests(new TooManyRequestsException("Too many postbacks", 30), request);

        assertProblem(response, HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("30");
    }

    @Test
    void responseStatus_keepsItsStatus() {
        assertProblem(handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size"), request), HttpStatus.BAD_REQUEST);
    }

    @Test
    void dataIntegrity_returns409() {
        assertProblem(handler.handleDataIntegrity(new DataIntegrityViolationException("uk_email"), request), HttpStatus.CONFLICT);
    }

    @Test
    void springErrorWithStatus_keepsItsStatus() {
        assertProblem(handler.handleUnexpected(new HttpRequestMethodNotSupportedException("DELETE"), request),
                HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test
    void unexpectedError_returns500WithoutTechnicalMessage() {
        ResponseEntity<ProblemDetail> response = handler.handleUnexpected(new NullPointerException("secret sql"), request);

        assertProblem(response, HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getDetail()).doesNotContain("secret sql");
    }
}

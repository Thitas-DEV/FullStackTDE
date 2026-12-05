package com.unifan.FullStackTDE.exception;

import com.unifan.FullStackTDE.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private HttpServletRequest mockRequest(String uri) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(uri);
        return request;
    }

    @Test
    void shouldReturnStructuredJsonForDomainExceptions() {
        ResponseEntity<ApiErrorResponse> notFound = handler.handleNotFound(
                new ResourceNotFoundException("Curso não encontrado"), mockRequest("/courses/99"));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
        assertNotNull(notFound.getBody());
        assertEquals(404, notFound.getBody().getStatus());
        assertEquals("Curso não encontrado", notFound.getBody().getMessage());
        assertEquals("/courses/99", notFound.getBody().getPath());

        ResponseEntity<ApiErrorResponse> conflict = handler.handleConflict(
                new ConflictException("E-mail já está em uso"), mockRequest("/auth/register"));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertEquals(409, conflict.getBody().getStatus());

        ResponseEntity<ApiErrorResponse> business = handler.handleBusiness(
                new BusinessException("roleId não é válido"), mockRequest("/auth/register"));
        assertEquals(HttpStatus.BAD_REQUEST, business.getStatusCode());
        assertEquals(400, business.getBody().getStatus());

        ResponseEntity<ApiErrorResponse> forbidden = handler.handleForbidden(
                new ForbiddenException("Sem permissão"), mockRequest("/questions/1"));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
        assertEquals(403, forbidden.getBody().getStatus());
    }

    @Test
    void shouldPreserveStatusAndReasonFromResponseStatusException() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.GONE, "Este link de convite expirou.");
        ResponseEntity<ApiErrorResponse> response = handler.handleResponseStatus(ex, mockRequest("/invites/abc"));

        assertEquals(HttpStatus.GONE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(410, response.getBody().getStatus());
        assertEquals("Este link de convite expirou.", response.getBody().getMessage());
    }
}

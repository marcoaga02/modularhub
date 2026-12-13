package com.marcoaga02.modularhub.core.config;

import com.marcoaga02.modularhub.core.api.dto.ErrorDTO;
import com.marcoaga02.modularhub.core.api.exception.CoreExceptionCodes;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseAccessDeniedHandlerTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final ErrorResponseAccessDeniedHandler handler = new ErrorResponseAccessDeniedHandler(JSON_MAPPER);

    @Test
    void handle_shouldWriteForbiddenErrorResponse() throws IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(new MockHttpServletRequest(), response, new AccessDeniedException("denied"));

        ErrorDTO body = JSON_MAPPER.readValue(response.getContentAsString(), ErrorDTO.class);
        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);
        assertThat(body.getErrorCode()).isEqualTo(CoreExceptionCodes.Access.DENIED);
        assertThat(body.getParams()).isEmpty();
        assertThat(body.getTimestamp()).isNotNull();
    }
}

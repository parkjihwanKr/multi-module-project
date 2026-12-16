package com.memecommerce.platform.lambda.http.response;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.error.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ApiErrorResponsesTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 409, 429, 500, 502})
  void preservesBusinessStatusAndNumericErrorCode(int status) throws Exception {
    BusinessException failure = new BusinessException("CATALOG-001", "catalog error", status) {};
    var response = ApiErrorResponses.from(failure, System.nanoTime());
    JsonNode body = MAPPER.readTree(response.getBody());
    assertEquals(status, response.getStatusCode());
    assertFalse(body.path("ok").asBoolean());
    assertEquals("CATALOG-001", body.path("error").asText());
    assertEquals("catalog error", body.path("message").asText());
  }

  @Test
  void preservesLegacyCustomExceptionContract() throws Exception {
    var response =
        ApiErrorResponses.from(
            new CustomException(409, "ORDER-045", "conflict"), System.nanoTime());
    assertEquals(409, response.getStatusCode());
    assertEquals("ORDER-045", MAPPER.readTree(response.getBody()).path("error").asText());
  }

  @Test
  void unexpectedFailureDoesNotExposeInternalMessage() {
    var response =
        ApiErrorResponses.unexpected(
            new IllegalStateException("secret internal endpoint"), System.nanoTime());
    assertEquals(500, response.getStatusCode());
    assertFalse(response.getBody().contains("secret internal endpoint"));
    assertTrue(response.getBody().contains("SERVER-ERROR"));
  }
}

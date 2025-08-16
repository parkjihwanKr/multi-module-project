package com.memecommerce.api.common;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public class Responses {
  private static final ObjectMapper om = new ObjectMapper();

  public static APIGatewayProxyResponseEvent ok(Object body) {
    return jsonResponse(200, body);
  }
  public static APIGatewayProxyResponseEvent created(Object body) {
    return jsonResponse(201, body);
  }
  public static APIGatewayProxyResponseEvent notFound() {
    return jsonResponse(404, Map.of("error", "not_found"));
  }
  public static APIGatewayProxyResponseEvent error(int status, String msg) {
    return jsonResponse(status, Map.of("error", msg));
  }

  private static APIGatewayProxyResponseEvent jsonResponse(int status, Object body) {
    try {
      return new APIGatewayProxyResponseEvent()
          .withStatusCode(status)
          .withBody(om.writeValueAsString(body))
          .withHeaders(Map.of("Content-Type", "application/json"));
    } catch (Exception e) {
      return new APIGatewayProxyResponseEvent()
          .withStatusCode(500)
          .withBody("{\"error\":\"serialization_error\"}");
    }
  }
}

package com.memecommerce.platform.lambda.http.gateway;

import static org.junit.jupiter.api.Assertions.*;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApiGwV2RequestAdapterTest {
  @Test
  void decodesUtf8Base64BodyOnlyOnce() {
    String json = "{\"message\":\"로그인 방법\"}";
    var event = new APIGatewayV2HTTPEvent();
    event.setBody(Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)));
    event.setIsBase64Encoded(true);
    var adapter = new ApiGwV2RequestAdapter(event);
    assertEquals(json, adapter.body());
    assertEquals(json, adapter.body());
  }

  @Test
  void preservesPlainBodyAndQueryValues() {
    var event = new APIGatewayV2HTTPEvent();
    event.setBody("plain body");
    event.setQueryStringParameters(Map.of("q", "상품#1", "sort", "RELEVANCE"));
    event.setPathParameters(Map.of("id", " product-1 "));
    var adapter = new ApiGwV2RequestAdapter(event);
    assertEquals("plain body", adapter.body());
    assertEquals("상품#1", adapter.queryParam("q"));
    assertEquals("product-1", adapter.pathParam("id"));
  }

  @Test
  void preservesAbsentBodyForHandlerValidation() {
    var event = new APIGatewayV2HTTPEvent();
    event.setIsBase64Encoded(true);
    assertNull(new ApiGwV2RequestAdapter(event).body());
  }

  @Test
  void rejectsMalformedBase64AsInvalidInput() {
    var event = new APIGatewayV2HTTPEvent();
    event.setIsBase64Encoded(true);
    event.setBody("%%%invalid%%%");
    assertThrows(IllegalArgumentException.class, () -> new ApiGwV2RequestAdapter(event).body());
  }
}

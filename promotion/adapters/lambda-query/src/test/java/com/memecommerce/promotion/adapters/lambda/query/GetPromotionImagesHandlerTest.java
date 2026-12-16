package com.memecommerce.promotion.adapters.lambda.query;

import static org.junit.jupiter.api.Assertions.*;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionResponse;
import java.lang.reflect.Proxy;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GetPromotionImagesHandlerTest {
  @Test
  void serializesBothImagesAndLegacyMissingMobileImage() throws Exception {
    for (boolean mobile : new boolean[] {true, false}) {
      var desktop = GetPromotionResponse.ImageResponse.builder().fileId("desktop")
          .fileKey("desktop.png").status("PENDING").build();
      var response = GetPromotionResponse.builder().id("promotion").imageRef(desktop)
          .mobileImageRef(mobile ? GetPromotionResponse.ImageResponse.builder()
              .fileId("mobile").fileKey("mobile.png").status("PENDING").build() : null).build();
      var service = (GetPromotionApplicationServiceV1) Proxy.newProxyInstance(
          getClass().getClassLoader(), new Class<?>[] {GetPromotionApplicationServiceV1.class},
          (proxy, method, args) -> response);
      var event = APIGatewayV2HTTPEvent.builder().withPathParameters(Map.of("id", "promotion")).build();
      var result = new GetPromotionHandler(service).handleRequest(event, null);
      assertEquals(200, result.getStatusCode());
      var data = new com.fasterxml.jackson.databind.ObjectMapper().readTree(result.getBody()).path("data");
      assertEquals("desktop.png", data.path("imageRef").path("fileKey").asText());
      if (mobile) assertEquals("mobile.png", data.path("mobileImageRef").path("fileKey").asText());
      else assertTrue(data.path("mobileImageRef").isNull() || data.path("mobileImageRef").isMissingNode());
    }
  }
}

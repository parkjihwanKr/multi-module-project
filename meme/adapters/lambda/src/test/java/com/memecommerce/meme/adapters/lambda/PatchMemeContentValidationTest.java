package com.memecommerce.meme.adapters.lambda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import java.lang.reflect.Proxy;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PatchMemeContentValidationTest {
  @Test
  void returnsBadRequestForInvalidContentWithoutCallingApplicationService() {
    var service = (MemeApplicationServiceV1) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] {MemeApplicationServiceV1.class}, (proxy, method, args) -> {
          throw new AssertionError("거부된 입력은 저장 서비스로 전달되면 안 됩니다.");
        });
    for (String invalid : new String[] {"<script>", "제목#", "씨-발"}) {
      var event = new APIGatewayV2HTTPEvent();
      event.setPathParameters(Map.of("id", "meme-1"));
      event.setBody("{\"name\":\"" + invalid + "\",\"description\":\"정상 설명\"}");
      var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
      authorizer.setLambda(Map.of("sub", "artist"));
      var context = new APIGatewayV2HTTPEvent.RequestContext();
      context.setAuthorizer(authorizer);
      event.setRequestContext(context);
      assertEquals(400, new PatchMemeHandler(service).handleRequest(event, null).getStatusCode());
    }
  }
}

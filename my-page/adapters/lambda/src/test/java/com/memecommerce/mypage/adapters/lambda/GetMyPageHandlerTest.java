package com.memecommerce.mypage.adapters.lambda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse.OrderHistoryResponse;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse.OrderSummaryHistoryResponse;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GetMyPageHandlerTest {
  private final MyPageApplicationServiceV1 service = mock(MyPageApplicationServiceV1.class);
  private final GetMyPageHandler handler = new GetMyPageHandler(service);
  private final Context context = mock(Context.class);

  private APIGatewayV2HTTPEvent event(String sub) {
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setLambda(Map.of("sub", sub));
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(authorizer);
    var event = new APIGatewayV2HTTPEvent();
    event.setRequestContext(requestContext);
    event.setQueryStringParameters(Map.of("sub", "other-user"));
    return event;
  }

  @Test
  void usesAuthorizerIdentityAndSerializesScreenContract() throws Exception {
    when(context.getAwsRequestId()).thenReturn("request-1");
    when(service.getMyPage(any())).thenReturn(GetMyPageResponse.builder()
        .sub("user-sub").nickname("밈냥이").role("USER")
        .myCartTotalCount(0).myProductTotalCount(0).myPromotionTotalCount(0)
        .myEmojiTotalCount(0).myMemeEmojiTotalCount(0)
        .orderSummaryHistorySnapshot(OrderSummaryHistoryResponse.builder()
            .histories(List.of(OrderHistoryResponse.builder().id("order-1")
                .status("PREPARE").totalPrice("4200").quantity(1L)
                .createdAt("2026-10-10T00:00:00Z").build()))
            .build()).build());

    var response = handler.handleRequest(event("user-sub"), context);
    var body = JsonMapperFactory.defaultMapper().readTree(response.getBody());

    assertEquals(200, response.getStatusCode());
    assertTrue(body.get("ok").asBoolean());
    assertEquals("user-sub", body.at("/data/sub").asText());
    assertEquals("USER", body.at("/data/role").asText());
    assertTrue(body.at("/data/orderSummaryHistorySnapshot/histories/0/totalPrice").isTextual());
    assertTrue(body.at("/data/orderSummaryHistorySnapshot/histories/0/quantity").isIntegralNumber());
    assertEquals("2026-10-10T00:00:00Z",
        body.at("/data/orderSummaryHistorySnapshot/histories/0/createdAt").asText());
    assertTrue(body.at("/data/orderSummaryHistorySnapshot/histories/0/paidAt").isMissingNode());
    verify(service).getMyPage(argThat(request -> "user-sub".equals(request.getSub())));
  }

  @Test
  void missingOrBlankSubRejectsBeforeQuerying() {
    assertEquals(403, handler.handleRequest(APIGatewayV2HTTPEvent.builder().build(), context).getStatusCode());
    assertEquals(403, handler.handleRequest(event(" "), context).getStatusCode());
    verifyNoInteractions(service);
  }

  @Test
  void preservesDomainHttpStatusEvenForNumericErrorCode() {
    when(service.getMyPage(any())).thenThrow(new MissingUserException());
    var response = handler.handleRequest(event("user-sub"), context);
    assertEquals(404, response.getStatusCode());
    assertTrue(response.getBody().contains("USER-001"));
  }

  @Test
  void unexpectedFailureReturnsKoreanMessage() {
    when(service.getMyPage(any())).thenThrow(new RuntimeException("internal database detail"));
    var response = handler.handleRequest(event("user-sub"), context);
    assertEquals(500, response.getStatusCode());
    assertTrue(response.getBody().contains("마이페이지 조회 중 오류가 발생했습니다."));
    assertFalse(response.getBody().contains("internal database detail"));
  }

  private static final class MissingUserException extends BusinessException {
    private MissingUserException() {
      super("USER-001", "사용자를 찾을 수 없습니다.", 404);
    }
  }
}

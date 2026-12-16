package com.memecommerce.promotion.adapters.lambda.register;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.RegisterPromotionResponse;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class RegisterPromotionHandlerTest {

  @Test
  void passesEmojiSalePeriodAndPromotionPeriodWithoutOverwritingEither() {
    assertAcceptedTarget("EMOJI", "b46604a5-aab7-4ee0-870c-7fd3c81e6d42");
  }

  @Test
  void acceptsProductRegistrationPayload() {
    assertAcceptedTarget("PRODUCT", "product-1");
  }

  @Test
  void acceptsMemeEmojiRegistrationPayload() {
    assertAcceptedTarget("MEME_EMOJI", "meme-emoji-1");
  }

  @Test
  void rejectsPromotionThatStartsBeforeTheTargetSalePeriod() {
    assertRejectedPeriod(
        "2026-09-14T23:59:00Z",
        "2026-09-27T14:59:00Z",
        "프로모션 시작 일시는 대상 상품 판매 시작 일시보다 빠를 수 없습니다.");
  }

  @Test
  void rejectsPromotionThatEndsAfterTheTargetSalePeriod() {
    assertRejectedPeriod(
        "2026-09-20T15:00:00Z",
        "2026-10-01T00:00:00Z",
        "프로모션 종료 일시는 대상 상품 판매 종료 일시보다 늦을 수 없습니다.");
  }

  @Test
  void rejectsForbiddenSymbolsAndProfanityBeforeCallingApplicationService() {
    RegisterPromotionApplicationServiceV1 service = request -> {
      throw new AssertionError("거부된 입력은 등록 서비스에 전달되면 안 됩니다.");
    };
    for (String invalid : new String[] {"프로모션#1", "<script>", "씨-발"}) {
      var request = event("PRODUCT", "product-1");
      request.setBody(request.getBody().replace("프로모션-1", invalid));
      var result = new RegisterPromotionHandler(service).handleRequest(request, context());
      assertEquals(400, result.getStatusCode());
    }
  }

  private static void assertAcceptedTarget(String targetType, String targetId) {
    AtomicReference<RegisterPromotionRequest> captured = new AtomicReference<>();
    RegisterPromotionApplicationServiceV1 service = request -> {
      captured.set(request);
      return RegisterPromotionResponse.of(
          "promotion-1", targetType, targetId, "대상 이름", "seller-1", "MAIN_BANNER",
          "DRAFT_SUBMITTED", "프로모션-1", "프로모션-1", "35000",
          "2026-09-20T15:00:00Z", "2026-09-27T14:59:00Z",
          "2026-08-01T00:00:00Z", "2026-08-01T00:00:00Z");
    };

    var response = new RegisterPromotionHandler(service).handleRequest(event(targetType, targetId), context());

    assertEquals(200, response.getStatusCode());
    assertEquals("seller-1", captured.get().getSub());
    assertEquals(targetType, captured.get().getTargetType());
    assertEquals(targetId, captured.get().getTargetId());
    assertEquals("대상 이름", captured.get().getTargetName());
    assertEquals("2026-09-15T00:00:00Z", captured.get().getTargetSaleStartAt().toString());
    assertEquals("2026-09-30T23:59:59Z", captured.get().getTargetSaleEndAt().toString());
    assertEquals("2026-09-20T15:00:00Z", captured.get().getStartAt().toString());
    assertEquals("2026-09-27T14:59:00Z", captured.get().getEndAt().toString());
    assertEquals("35000", captured.get().getPromotionFee().toPlainString());
  }

  private static void assertRejectedPeriod(
      String promotionStartAt,
      String promotionEndAt,
      String expectedMessage) {
    AtomicReference<RegisterPromotionRequest> captured = new AtomicReference<>();
    RegisterPromotionApplicationServiceV1 service = request -> {
      captured.set(request);
      throw new AssertionError("기간 검증에 실패한 요청은 서비스까지 전달되면 안 됩니다.");
    };

    var response = new RegisterPromotionHandler(service).handleRequest(
        event("EMOJI", "emoji-1", promotionStartAt, promotionEndAt), context());

    assertEquals(400, response.getStatusCode());
    assertFalse(captured.get() != null);
    assertTrue(response.getBody().contains(expectedMessage));
  }

  private static APIGatewayV2HTTPEvent event(String targetType, String targetId) {
    return event(targetType, targetId, "2026-09-20T15:00:00Z", "2026-09-27T14:59:00Z");
  }

  private static APIGatewayV2HTTPEvent event(
      String targetType,
      String targetId,
      String promotionStartAt,
      String promotionEndAt) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setBody("""
        {"targetType":"%s","targetId":"%s","targetName":"대상 이름","targetStatus":"ON_SALE",
        "targetSaleStartAt":"2026-09-15T00:00:00Z","targetSaleEndAt":"2026-09-30T23:59:59Z",
        "type":"MAIN_BANNER","title":"프로모션-1","description":"프로모션-1",
        "promotionFee":"35000","startAt":"%s","endAt":"%s","timeZone":"Asia/Seoul"}
        """.formatted(targetType, targetId, promotionStartAt, promotionEndAt));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setLambda(Map.of("sub", "seller-1", "role", "SELLER"));
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(authorizer);
    event.setRequestContext(requestContext);
    return event;
  }

  private static Context context() {
    return (Context) Proxy.newProxyInstance(
        RegisterPromotionHandlerTest.class.getClassLoader(), new Class<?>[] {Context.class},
        (proxy, method, args) -> "getAwsRequestId".equals(method.getName()) ? "request-1" : null);
  }
}

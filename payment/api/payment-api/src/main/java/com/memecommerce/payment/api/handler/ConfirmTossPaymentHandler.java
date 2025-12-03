package com.memecommerce.payment.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.infra.order.factory.OrderServiceFactory;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.service.OrderServiceV1;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.converter.PaymentView;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.service.PaymentCommandServiceV1;
import com.memecommerce.payment.infra.toss.factory.TossPaymentServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

/**
 * Routing: POST /v1/orders/{orderId}/payments/confirm
 * Lambda: payment-api-confirm
 *
 * 역할:
 *  - Path의 orderId 추출/검증
 *  - Body DTO 바인딩 + Bean Validation
 *  - (선택) path orderId == body orderId 교차 검증
 *  - Spec 변환 후 도메인 서비스에 위임 (PG 호출은 서비스 내부의 PaymentProvider가 담당)
 */

// error fix
@Slf4j
public class ConfirmTossPaymentHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();
  // 도메인 서비스: 내부에서 PaymentProvider(포트) 사용
  private static final PaymentCommandServiceV1 paymentService
      = TossPaymentServiceFactory.fromEnv();
  private static final OrderServiceV1 orderService = OrderServiceFactory.fromEnv();
  private static final ObjectMapper OM = new ObjectMapper();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    long t0ms = System.nanoTime() / 1_000_000;
    try {
      // 1) Path param
      String orderId = Optional.ofNullable(event.getPathParameters()).map(m -> m.get("orderId")).orElse(null);

      // 2) Order 존재 유무 확인
      Order order = orderService.findById(orderId);
      if (orderId == null || orderId.isBlank())
        return ApiErrorResponses.badRequest(
            "BAD_REQUEST", "orderId is required", t0ms);

      // 3) Body -> DTO
      ObjectNode body = parseOrEmpty(event.getBody());
      PaymentRequestDto.CreateOneDto dto
          = OM.treeToValue(body, PaymentRequestDto.CreateOneDto.class);

      // 4) Bean Validation
      Set<ConstraintViolation<PaymentRequestDto.CreateOneDto>> violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        String msg = violations.stream()
            .map(v -> v.getPropertyPath() + ": " + v.getMessage())
            .collect(Collectors.joining(", "));
        return ApiErrorResponses.badRequest("VALIDATION_ERROR", msg, t0ms);
      }

      // 5) Spec 변환 (총액=amount, 통화, 멱등키 필수 / 단가/수량 모르면 null)
      var spec = PaymentApiConverter.toConfirmSpec(
          orderId,
          dto.getProductId(),
          "TOSS",
          dto.getTossPaymentConfirmDto().getPaymentKey(),
          dto.getTossPaymentConfirmDto().getIdempotencyKey(),
          dto.getProductPrice(),
          dto.getProductQuantity(),
          BigDecimal.valueOf(dto.getTossPaymentConfirmDto().getAmount()),
          dto.getTossPaymentConfirmDto().getCurrency());

      // 6) 도메인 서비스 위임 (PG 호출은 PaymentProvider가 내부에서 수행)
      Payment payment = paymentService.confirmAndApply(spec);

      // 7) OrderPaid 이벤트를 orders-queue(SQS)에 발행
      orderService.markPaid(
          PaymentApiConverter.toOrderPaymentSpec(spec));

      // 8) 응답
      var view = PaymentView.toView(payment);
      ObjectNode item = OM.convertValue(view, ObjectNode.class);

      var payload = OM.createObjectNode()
          .put("ok", true)
          .set("payment", item);

      String requestId = Optional.ofNullable(event.getRequestContext())
          .map(APIGatewayV2HTTPEvent.RequestContext::getRequestId)
          .orElse("");
      return ApiSuccessResponses.ok(payload, t0ms, requestId);

    } catch (IllegalArgumentException | IllegalStateException bad) {
      log.warn(bad.getMessage());
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0ms);
    } catch (NoSuchElementException nee) {
      log.warn(nee.getMessage());
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0ms);
    } catch (ConditionalCheckFailedException ccfe) {
      log.warn(ccfe.getMessage());
      return ApiErrorResponses.conflict(
          "VERSION_CONFLICT", "다른 수정이 먼저 저장되었습니다. 화면을 새로고침 후 다시 시도하세요.", t0ms);
    } catch (JsonProcessingException jpe) {
      log.warn(jpe.getMessage());
      return ApiErrorResponses.serverError(
          "PAYMENT_SQS_SERIALIZE_ERROR",
          "주문 후속 처리를 위한 메시지 직렬화에 실패했습니다.", t0ms);
    } catch (UnsupportedOperationException uoe) {
      log.warn(uoe.getMessage());
      return ApiErrorResponses.serverError(
          "NOT-SUPPORTED-PROVIDER-ERROR", uoe.getMessage(), t0ms);
    } catch (Exception e) {
      log.warn(e.getMessage());
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0ms);
    }
  }

  private static ObjectNode parseOrEmpty(String raw) throws Exception {
    if (raw == null || raw.isBlank()) return OM.createObjectNode();
    return (ObjectNode) OM.readTree(raw);
  }
}

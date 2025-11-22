package com.memecommerce.payment.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.dto.TossPaymentRequestDto;
import com.memecommerce.payment.domain.service.PaymentCommandServiceV1;
import com.memecommerce.payment.infra.factory.PaymentServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Routing: POST /v1/orders/{orderId}/payment/confirm
 * Lambda: payment-api-confirm
 *
 * 역할:
 *  - Path의 orderId 추출/검증
 *  - Body DTO 바인딩 + Bean Validation
 *  - (선택) path orderId == body orderId 교차 검증
 *  - Spec 변환 후 도메인 서비스에 위임 (PG 호출은 서비스 내부의 PaymentProvider가 담당)
 */
public class ConfirmPaymentHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ObjectMapper OM = new ObjectMapper();
  private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

  // 도메인 서비스: 내부에서 PaymentProvider(포트) 사용
  private static final PaymentCommandServiceV1 paymentService = PaymentServiceFactory.fromEnv();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent e, Context ctx) {
    long t0ms = System.nanoTime() / 1_000_000;
    try {
      // 1) Path param
      String orderId = Optional.ofNullable(e.getPathParameters()).map(m -> m.get("orderId")).orElse(null);
      if (orderId == null || orderId.isBlank()) {
        return ApiErrorResponses.badRequest("BAD_REQUEST", "orderId is required", t0ms);
      }

      // 2) Body -> DTO
      ObjectNode body = parseOrEmpty(e.getBody());
      TossPaymentRequestDto.ConfirmDto dto = OM.treeToValue(body, TossPaymentRequestDto.ConfirmDto.class);

      // 3) Bean Validation
      Set<ConstraintViolation<TossPaymentRequestDto.ConfirmDto>> violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        String msg = violations.stream()
            .map(v -> v.getPropertyPath() + ": " + v.getMessage())
            .collect(Collectors.joining(", "));
        return ApiErrorResponses.badRequest("VALIDATION_ERROR", msg, t0ms);
      }

      // 4) Spec 변환 (총액=amount, 통화, 멱등키 필수 / 단가/수량 모르면 null)
      var spec = PaymentApiConverter.toConfirmSpec(
          orderId,
          dto.getProductId(),
          "TOSS",
          dto.getPaymentKey(),
          dto.getIdempotencyKey(),
          /* productPrice */ null,
          /* productQuantity */ null,
          BigDecimal.valueOf(dto.getAmount()),
          dto.getCurrency()
      );

      // 5) 도메인 서비스 위임 (PG 호출은 PaymentProvider가 내부에서 수행)
      var result = paymentService.confirmAndApply(spec);

      // 6) 응답
      var payload = OM.createObjectNode()
          .put("ok", true)
          .put("orderId", orderId)
          .put("paymentId", result.getPaymentKeyId());  // 도메인 결과 반영
      String requestId = Optional.ofNullable(e.getRequestContext())
          .map(APIGatewayV2HTTPEvent.RequestContext::getRequestId)
          .orElse("");
      return ApiSuccessResponses.ok(payload, t0ms, requestId);

    } catch (Exception ex) {
      return ApiErrorResponses.serverError("INTERNAL", ex.getClass().getSimpleName() + ": " + ex.getMessage(), t0ms);
    }
  }

  private static ObjectNode parseOrEmpty(String raw) throws Exception {
    if (raw == null || raw.isBlank()) return OM.createObjectNode();
    return (ObjectNode) OM.readTree(raw);
  }
}

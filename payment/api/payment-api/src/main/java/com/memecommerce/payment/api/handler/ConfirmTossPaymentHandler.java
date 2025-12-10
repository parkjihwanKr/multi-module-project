package com.memecommerce.payment.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.domain.converter.OrderPaymentSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.converter.PaymentView;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.infra.toss.factory.TossPaymentServiceFactory;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.port.service.UserServiceV1;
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

@Slf4j
public class ConfirmTossPaymentHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();
  // 도메인 서비스: 내부에서 PaymentProvider(포트) 사용
  private static final UserServiceV1 userService = UserPorts.userService();
  private static final PaymentCommandServiceV1 paymentService
      = TossPaymentServiceFactory.fromEnv();
  private static final OrderServiceV1 orderService = OrderPorts.orderService();
  private static final ObjectMapper OM = new ObjectMapper();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    // 1) sub 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "유효한 사용자 정보가 없습니다.", t0);

    // 2) Path param
    String orderId = Optional.ofNullable(event.getPathParameters())
        .map(m -> m.get("orderId"))
        .orElse(null);
    if (orderId == null || orderId.isBlank())
      return ApiErrorResponses.badRequest(
          "BAD_REQUEST", "orderId path parameter가 비어 있습니다.", t0);
    try {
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
        return ApiErrorResponses.badRequest("VALIDATION_ERROR", msg, t0);
      }

      // 5) Order 존재 유무 확인
      Order order = orderService.findByIdAndValidIdempotencyKey(
          orderId, dto.getTossPaymentConfirmDto().getIdempotencyKey());

      // 6) 주문한 닉네임과 로그인한 닉네임이 일치하는지?
      String nickname = userService.getNickname(sub);
      if(!order.getOrderedNickname().equals(nickname))
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_NICKNAME);

      // 7) orderId, order.getId 검증
      if(!order.getId().equals(orderId))
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);

      // 8) Spec 변환 (총액=amount, 통화, 멱등키 필수 / 단가/수량 모르면 null)
      PaymentConfirmSpec spec = PaymentApiConverter.toConfirmSpec(
          orderId,
          dto.getProductId(),
          PaymentProvider.TOSS.getCode(),
          dto.getTossPaymentConfirmDto().getPaymentKey(),
          order.getIdempotencyKey(),
          dto.getProductPrice(),
          dto.getProductQuantity(),
          BigDecimal.valueOf(dto.getTossPaymentConfirmDto().getAmount()),
          dto.getTossPaymentConfirmDto().getCurrency());

      // 9) 도메인 서비스 위임 (PG 호출은 PaymentProvider가 내부에서 수행)
      Payment payment = paymentService.confirmAndApply(spec);

      // 10) 주문 결제 완료
      OrderPaymentSpec orderPaymentSpec
          = PaymentApiConverter.toOrderPaymentSpec(spec);
      orderService.markPaid(orderPaymentSpec);

      // 11) 응답
      PaymentView view = PaymentView.toView(payment);
      StandardResponse<PaymentView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(
          payload, t0, event.getRequestContext().getRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      orderService.markCancelled(orderId, bad.getMessage());
      log.warn(bad.getMessage());
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      orderService.markCancelled(orderId, nee.getMessage());
      log.warn(nee.getMessage());
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (ConditionalCheckFailedException ccfe) {
      orderService.markCancelled(orderId, ccfe.getMessage());
      log.warn(ccfe.getMessage());
      return ApiErrorResponses.conflict(
          "VERSION_CONFLICT",
          "다른 수정이 먼저 저장되었습니다. 화면을 새로고침 후 다시 시도하세요.", t0);
    } catch (JsonProcessingException jpe) {
      orderService.markCancelled(orderId, jpe.getMessage());
      log.warn(jpe.getMessage(), jpe);
      return ApiErrorResponses.serverError(
          "PAYMENT_SERIALIZE_ERROR",
          "결제 처리 중 직렬화에 실패했습니다. 잠시 후 다시 시도해주세요.", t0);
    } catch (UnsupportedOperationException uoe) {
      orderService.markCancelled(orderId, uoe.getMessage());
      log.warn(uoe.getMessage());
      return ApiErrorResponses.serverError(
          "NOT-SUPPORTED-PROVIDER-ERROR", uoe.getMessage(), t0);
    } catch (OrderCustomException | PaymentCustomException ce) {
      orderService.markCancelled(orderId, ce.getMessage());
      log.warn(ce.getMessage());
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, ce.getMessage(), t0);
    } catch (Exception e) {
      orderService.markCancelled(orderId, e.getMessage());
      log.error("Unexpected error in ConfirmTossPaymentHandler", e);
      return ApiErrorResponses.serverError(
          "SERVER_ERROR",
          "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해주세요.", t0);
    }
  }

  private static ObjectNode parseOrEmpty(String raw) throws Exception {
    if (raw == null || raw.isBlank()) return OM.createObjectNode();
    return (ObjectNode) OM.readTree(raw);
  }
}

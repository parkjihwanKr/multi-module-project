package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

/*
 * PrepareOrderHandler(v1) -> CheckOutOrderHandler(v1) : PREPARE + CREATE 통합 처리 핸들러
 * Lambda Func name : orders-adapters-checkout
 * Route Path : POST /v1/orders/checkout
 *
 * 변경 이유 :
 *  - 두 번의 네트워크 비용 축소 : PREPARE, CREATE -> CHECKOUT 한 번으로 축소
 *  - Idempotency-Key를 만드는 방식 변경 :
 *    서버에서 CHECK_OUT#my-id, REFUND#my-id 만드는 방식 -> Client에서 만들고 Header로 보내는 방식 수정
 *    실무에서 또한 Idempotency-key는 헤더로 보내는 방식을 일반적으로 많이 씀
 *  - PII(개인 정보 식별 정보)에 해당하는 정보는 기존대로 RequestDto안에 넣어서 처리
 *
 * 요청 예시 :
 *   curl -X POST "https://api.example.com/v1/orders/checkout" \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: 3d7f3b5a-2b7d-4c7a-a8b9-8e6b3f4c2a11" \
  -d '{
    "productId": "p-123",
    "qty": 2,
    "recipient": {
      "name": "홍길동",
      "phone": "01012345678"
    },
    "recipientAddress": {
      "zipCode": "06236",
      "address1": "서울 강남구 테헤란로 123",
      "address2": "101동 1001호"
    },
    "paymentMethod": "TOSS_CARD"
  }'
  *
 * 어떻게 바뀌냐? : PREPARE 과정에서 먼저 내려주던 orderId, IdempotencyKey를 서버에서 내려주던 것을 변경
 * orderId는 그대로 서버가 만들지만, IdempotencyKey를 만드는 것은 Client 쪽으로 내려감.
 * 이로 인해, OrderStatus.PREPARE 과정의 삭제 후, 후속 처리가 필요함
 *
 * Client에서 Idempotency-key는 header로 보낼 것
 * PII 정보는 RequestDto 안에 넣을 것
 * */
@Slf4j
public class PrepareOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final OrderApplicationServiceV2 orderApplicationService
      = PlatformWiring.orderApplicationService();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    // 1) sub 검증
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "유효한 사용자 정보가 없습니다.", t0);

    try {
      // 3) OrderRequestDto 정합성 확인
      OrderRequestDto.PrepareDto dto
          = OM.readValue(request.body(), OrderRequestDto.PrepareDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) ApplicationService에게 전체 prepare 유스케이스 위임
      PrepareOrderResponse result
          = orderApplicationService.prepare(
              OrderApiConverter.toPrepareCommand(dto, sub));

      // 5) Order 응답 뷰 구성
      OrderView view = OrderView.toIdempotencyKeyView(
          result.getOrderId(),
          result.getIdempotencyKey(),
          result.getReservedAt(),
          result.isDuplicated());

      // 6) 응답 반환
      StandardResponse<OrderView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest(
          "BAD_REQUEST", "요청 JSON 형식이 올바르지 않습니다.", t0);
    } catch (IllegalArgumentException iae) {
      // converter/command 생성 중 잘못된 인자 등: 400 확정
      return ApiErrorResponses.badRequest("BAD_REQUEST", iae.getMessage(), t0);
    } catch (DomainException de) {
      String errorCode = safe(de.getErrorCode());
      if (isConflict(errorCode)) {
        return ApiErrorResponses.conflict(errorCode, de.getMessage(), t0);
      }
      log.warn("domain error (mapped to 500): code={}, msg={}", errorCode, de.getMessage());
      return ApiErrorResponses.serverError(
          errorCode.isBlank() ? "SERVER-ERROR" : errorCode, de.getMessage(), t0);
    } catch (Exception e) {
      log.error("prepare order error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private static boolean isConflict(String errorCode) {
    if (errorCode == null) return false;
    String c = errorCode.trim().toUpperCase();
    return c.equals("CONFLICT")
        || c.equals(ErrorCode.CONFLICT.getCode())
        || c.contains("CONFLICT")
        || c.contains("DUPLICATE");
  }

  private static String safe(String v) {
    return v == null ? "" : v;
  }
}

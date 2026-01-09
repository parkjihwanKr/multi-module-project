package com.memecommerce.order.api.handler;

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
import com.memecommerce.order.app.service.OrderApplicationServiceV2;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.app.usecase.result.PrepareOrderResult;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : orders-api-prepare
// Route Path : /v1/orders/prepare
/**
 * orders-api이지만, API GATEWAY는 product-api로 정의함.
 * 이유 : order-api base url : `/v1` product-api base url : `/v1/products`
 * API GATEWAY는 prefix에 강하게 의존하여, 아무리 order-api안에 PrepareOrderHandler를 넣어도
 * prefix `/v1/products/**` 규칙에 의해서 products-api 안에서 PrepareOrderHandler를 찾기 때문
 */
@Slf4j
public class PrepareOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final OrderApplicationServiceV2 orderApplicationService
      = OrderPorts.orderApplicationService();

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
      PrepareOrderCommand command = OrderApiConverter.toPrepareCommand(dto, sub);
      PrepareOrderResult result = orderApplicationService.prepareOrder(command);

      // 5) Order 응답 뷰 구성
      OrderView view = OrderView.toIdempotencyKeyView(
          result.getOrderId(),
          result.getIdempotencyKey(),
          result.getExpiresAt(),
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

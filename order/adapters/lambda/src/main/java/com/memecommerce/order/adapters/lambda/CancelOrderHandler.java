package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : orders-adapters-cancel
// Route Path : PATCH /v1/orders/{orderId}/cancel
@Slf4j
public class CancelOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final OrderApplicationServiceV2 orderApplicationService
      = PlatformWiring.orderApplicationService();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);

    // 1) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);
    }

    // 로그 컨텍스트: 어떤 예외가 나도 orderId/productId가 남도록
    String orderId = null;
    String productId = null;
    String idempotencyKey = null;

    try {
      // 2) PathParam에서 orderId 추출 (PATCH /v1/orders/{orderId}/cancel)
      String pathOrderId = null;
      if (event.getPathParameters() != null)
        pathOrderId = event.getPathParameters().get("orderId");
      if (pathOrderId == null || pathOrderId.isBlank())
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId(path parameter)가 누락되었습니다.", t0);
      orderId = pathOrderId;

      // 3) Body 파싱 + DTO 검증
      OrderRequestDto.CancelOneDto dto =
          OM.readValue(request.body(), OrderRequestDto.CancelOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) cancel 실행
      CancelOrderResponse response
          = orderApplicationService.cancel(
              OrderApiConverter.toCancelRequest(dto, orderId, sub));

      // 5) 응답 뷰 반환
      StandardResponse<OrderView> payload = StandardResponse.ok(
          OrderView.toCancelView(
              response.getOrderId(), response.getProductId(),
              response.getQuantity(), response.getOrderStatus()));
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (JsonProcessingException jpe) {
      log.warn("CancelOrderHandler JSON parse error reqId={} sub={} orderId={} productId={}",
          context.getAwsRequestId(), sub, safe(orderId), safe(productId), jpe);
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON 파싱 오류", t0);
    } catch (IllegalArgumentException iae) {
      log.warn("CancelOrderHandler bad request reqId={} sub={} orderId={} productId={} idemKey={}: {}",
          context.getAwsRequestId(), sub, safe(orderId), safe(productId), safe(idempotencyKey),
          iae.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (IllegalStateException ise) {
      log.warn("CancelOrderHandler illegal state reqId={} sub={} orderId={} productId={} idemKey={}: {}",
          context.getAwsRequestId(), sub, safe(orderId), safe(productId), safe(idempotencyKey),
          ise.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), ise.getMessage(), t0);
    } catch (DomainException de) {
      log.warn("CancelOrderHandler domain error reqId={} sub={} orderId={} productId={} idemKey={} code={} msg={}",
          context.getAwsRequestId(), sub, safe(orderId), safe(productId), safe(idempotencyKey),
          de.getErrorCode(), de.getMessage());
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      log.error("CancelOrderHandler server error reqId={} sub={} orderId={} productId={} idemKey={}",
          context.getAwsRequestId(), sub, safe(orderId), safe(productId), safe(idempotencyKey), e);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }

  private static String safe(String v) {
    return (v == null || v.isBlank()) ? "-" : v;
  }
}

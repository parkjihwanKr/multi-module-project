package com.memecommerce.order.adapters.lambda.cancel;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.wiring.cancel.CancelOrderWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : cancel-orders-adapters
// Route Path : PATCH /v1/orders/{orderId}/cancel
@Slf4j
public class CancelOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final CancelUnpaidOrderApplicationServiceV1 applicationService;

  public CancelOrderHandler(CancelUnpaidOrderApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  public CancelOrderHandler() {
    this(CancelOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", t0);
    }

    String orderId = null;
    String targetId = null;
    String idempotencyKey = null;

    try {
      String pathOrderId = null;
      if (event.getPathParameters() != null) {
        pathOrderId = event.getPathParameters().get("orderId");
      }
      if (pathOrderId == null || pathOrderId.isBlank()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId(path parameter)는 필수입니다.", t0);
      }
      orderId = pathOrderId;

      OrderRequestDto.CancelOneDto dto =
          OM.readValue(request.body(), OrderRequestDto.CancelOneDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      CancelOrderResponse response =
          applicationService.cancel(OrderApiConverter.toCancelRequest(dto, orderId, sub));

      StandardResponse<CancelOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (JsonProcessingException jpe) {
      log.warn("CancelOrderHandler JSON parse error reqId={} sub={} orderId={} targetId={}",
          context.getAwsRequestId(), sub, safe(orderId), safe(targetId), jpe);
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON을 파싱할 수 없습니다.", t0);
    } catch (IllegalArgumentException iae) {
      log.warn("CancelOrderHandler bad request reqId={} sub={} orderId={} targetId={} idemKey={}: {}",
          context.getAwsRequestId(), sub, safe(orderId), safe(targetId), safe(idempotencyKey),
          iae.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (IllegalStateException ise) {
      log.warn("CancelOrderHandler illegal state reqId={} sub={} orderId={} targetId={} idemKey={}: {}",
          context.getAwsRequestId(), sub, safe(orderId), safe(targetId), safe(idempotencyKey),
          ise.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), ise.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("CancelOrderHandler server error reqId={} sub={} orderId={} targetId={} idemKey={}",
          context.getAwsRequestId(), sub, safe(orderId), safe(targetId), safe(idempotencyKey), e);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }

  private static String safe(String v) {
    return (v == null || v.isBlank()) ? "-" : v;
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}

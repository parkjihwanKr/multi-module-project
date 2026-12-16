package com.memecommerce.order.adapters.lambda.cancel;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.wiring.cancel.CancelOrderWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda 함수명: cancel-orders-adapters
// 요청 경로: PATCH /v1/orders/{id}/cancel
@Slf4j
public class CancelOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  private final CancelUnpaidOrderApplicationServiceV1 applicationService;

  public CancelOrderHandler(CancelUnpaidOrderApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public CancelOrderHandler() {
    this(CancelOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    String orderId = null;
    String targetId = null;
    String idempotencyKey = null;
    String sub = null;
    try {
      GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);

      sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", startedAtNanos);
      }

      String pathOrderId = null;
      if (event.getPathParameters() != null) {
        pathOrderId = event.getPathParameters().get("id");
      }
      if (pathOrderId == null || pathOrderId.isBlank()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId는 필수입니다.", startedAtNanos);
      }
      orderId = pathOrderId;

      OrderRequestDto.CancelOneDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.CancelOneDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      CancelOrderResponse response =
          applicationService.cancel(OrderApiConverter.toCancelRequest(dto, orderId, sub));

      StandardResponse<CancelOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      log.warn(
          "CancelOrderHandler JSON parse error reqId={} sub={} orderId={} targetId={}",
          (context == null ? null : context.getAwsRequestId()),
          sub,
          safe(orderId),
          safe(targetId),
          exception);
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON을 파싱할 수 없습니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      log.warn(
          "CancelOrderHandler bad request reqId={} sub={} orderId={} targetId={} idemKey={}: {}",
          (context == null ? null : context.getAwsRequestId()),
          sub,
          safe(orderId),
          safe(targetId),
          safe(idempotencyKey),
          exception.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error(
          "CancelOrderHandler server error reqId={} sub={} orderId={} targetId={} idemKey={}",
          (context == null ? null : context.getAwsRequestId()),
          sub,
          safe(orderId),
          safe(targetId),
          safe(idempotencyKey),
          exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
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

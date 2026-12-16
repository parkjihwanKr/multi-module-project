package com.memecommerce.order.adapters.lambda.refund;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.response.RefundOrderResponse;
import com.memecommerce.order.wiring.refund.RefundOrderWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

// Lambda 함수명: refund-order-adapters
// 요청 경로: PATCH /v1/orders/{id}/refund
public class RefundOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final RefundOrderApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  public RefundOrderHandler(RefundOrderApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public RefundOrderHandler() {
    this(RefundOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var request = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      String pathOrderId = null;
      if (event.getPathParameters() != null) pathOrderId = event.getPathParameters().get("id");
      if (pathOrderId == null || pathOrderId.isBlank())
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId가 전송되지 않았습니다.", startedAtNanos);

      if ("GET /{id}/refund/review".equals(event.getRouteKey()) || "POST /{id}/refund/review".equals(event.getRouteKey())) {
        String role = AuthClaims.extractRole(request);
        if (!"ADMIN".equalsIgnoreCase(role) && !"ROLE_ADMIN".equalsIgnoreCase(role))
          return ApiErrorResponses.forbidden("FORBIDDEN", "환불 검토 권한이 필요합니다.", startedAtNanos);
        if ("GET /{id}/refund/review".equals(event.getRouteKey())) {
          return ApiSuccessResponses.ok(StandardResponse.ok(applicationService.getReturnRefundReview(pathOrderId)),
              startedAtNanos, context == null ? null : context.getAwsRequestId());
        }
        var review = MAPPER.readTree(request.body());
        var cost = review == null ? null : review.get("returnShippingCost");
        if (cost == null || !cost.isIntegralNumber() || !cost.canConvertToLong())
          return ApiErrorResponses.badRequest("BAD-REQUEST", "반환 비용을 원 단위로 입력해 주세요.", startedAtNanos);
        String evidence = review.path("evidence").asText("").trim();
        if (evidence.length() > 255)
          return ApiErrorResponses.badRequest("BAD-REQUEST", "비용 확인 근거는 255자까지 입력할 수 있습니다.", startedAtNanos);
        var approved = applicationService.approveReturnRefund(pathOrderId, cost.longValue(), evidence);
        return ApiSuccessResponses.ok(StandardResponse.ok(approved), startedAtNanos,
            context == null ? null : context.getAwsRequestId());
      }

      OrderRequestDto.RefundDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.RefundDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);

      RefundOrderResponse response =
          applicationService.refund(OrderApiConverter.toRefundOrderCommand(dto, pathOrderId, sub));

      StandardResponse<RefundOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}

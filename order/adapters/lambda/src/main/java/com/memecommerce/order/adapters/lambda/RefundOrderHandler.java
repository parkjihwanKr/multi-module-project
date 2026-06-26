package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.response.RefundOrderResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Lambda Func name : refund-order-adapters
// Route Path : PATCH /v1/orders/{orderId}/refund
public class RefundOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final OrderApplicationServiceV2 orderApplicationService
      = PlatformWiring.orderApplicationService();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    try {
      String pathOrderId = null;
      if (event.getPathParameters() != null)
        pathOrderId = event.getPathParameters().get("orderId");
      if (pathOrderId == null || pathOrderId.isBlank())
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId(path parameter)가 전송되지 않았습니다.", t0);

      OrderRequestDto.RefundDto dto =
          OM.readValue(request.body(), OrderRequestDto.RefundDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      RefundOrderResponse response = orderApplicationService.refundSync(
          OrderApiConverter.toRefundOrderCommand(dto, pathOrderId, sub));

      StandardResponse<RefundOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "Error", t0);
    }
  }
}


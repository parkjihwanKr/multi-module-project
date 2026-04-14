package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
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
      // 1) PathParam에서 orderId 추출 (PATCH /v1/orders/{orderId}/refund)
      String pathOrderId = null;
      if (event.getPathParameters() != null)
        pathOrderId = event.getPathParameters().get("orderId");
      if (pathOrderId == null || pathOrderId.isBlank())
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId(path parameter)가 누락되었습니다.", t0);

      // 2) DTO 검증
      OrderRequestDto.RefundDto dto =
          OM.readValue(request.body(), OrderRequestDto.RefundDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 3) 응답 반환
      RefundOrderResponse result = orderApplicationService.refundSync(
          OrderApiConverter.toRefundOrderCommand(dto, pathOrderId, sub));

      // 4) 응답 뷰 반환
      OrderView view = OrderView.toRefundView(result);
      StandardResponse<OrderView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "Error", t0);
    }
  }
}

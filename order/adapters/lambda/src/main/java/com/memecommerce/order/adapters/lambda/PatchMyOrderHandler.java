package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.port.service.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.result.UpdateOrderResult;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.platform.adapters.core.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.core.response.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.core.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.core.response.GatewayRequestParams;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Lambda Func name : orders-api-patch
// Route Path : PATCH /v1/orders/{orderId}
public class PatchMyOrderHandler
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
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) sub 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

    try {
      // 3) Route Path orderId 추출
      String orderId = GatewayRequestParams.requirePathParam(request, "orderId");

      // 4) DTO 검증
      OrderRequestDto.UpdateOneDto dto =
          OM.readValue(request.body(), OrderRequestDto.UpdateOneDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 5) Order 오케스트레이션 레벨 처리
      UpdateOrderResult orderResult
          = orderApplicationService.update(
              OrderApiConverter.toUpdateCommand(sub, orderId, dto));

      // 6) 응답 뷰 반환
      OrderView view = OrderApiConverter.toUpdateView(orderResult);
      StandardResponse<OrderView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (DomainException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }

}

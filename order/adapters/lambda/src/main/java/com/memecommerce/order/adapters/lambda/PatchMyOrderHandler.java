package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.response.PatchOrderResponse;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Lambda Func name : patch-order-adapters
// Route Path : PATCH /v1/orders/{id}
public class PatchMyOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final OrderApplicationServiceV2 orderApplicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  public PatchMyOrderHandler(){
    this(PlatformWiring.orderApplicationService());
  }

  public PatchMyOrderHandler (OrderApplicationServiceV2 orderApplicationService){
    this.orderApplicationService = orderApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) jwt token 안에서 sub 추출
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", t0);

    try {
      // 3) Route Path orderId 추출
      String id = GatewayRequestParams.requirePathParam(request, "id");

      // 4) DTO 寃占?
      OrderRequestDto.PatchOneDto dto =
          OM.readValue(request.body(), OrderRequestDto.PatchOneDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 5) Order ?占쏙옙??占쏀듃?占쎌씠???占쎈꺼 泥섎━
      PatchOrderResponse response
          = orderApplicationService.patch(
              OrderApiConverter.toPatchRequest(sub, id, dto));

      // 6) ?占쎈떟 占?諛섑솚
      StandardResponse<PatchOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), jpe.getOriginalMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    }  catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }

}


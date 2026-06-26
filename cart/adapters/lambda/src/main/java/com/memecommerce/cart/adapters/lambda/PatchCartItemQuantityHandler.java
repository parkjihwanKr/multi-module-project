package com.memecommerce.cart.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.cart.api.converter.CartApiConverter;
import com.memecommerce.cart.api.dto.CartRequestDto;
import com.memecommerce.cart.api.dto.CartRequestDto.PatchQuantityDto;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.usecase.response.PatchCartItemQuantityResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/*
* Lambda Function Name : patch-cart-item-quantity-adapters
* Route Path           : PATCH /v1/carts/items/{id}/quantity
* */
public class PatchCartItemQuantityHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CartApplicationServiceV1 cartApplicationService;
  public PatchCartItemQuantityHandler(CartApplicationServiceV1 cartApplicationService){
    this.cartApplicationService = cartApplicationService;
  }
  public PatchCartItemQuantityHandler(){
    this(PlatformWiring.cartApplicationService());
  }
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 1) 사용자 인증 정보 확인
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 2) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest,"id");

      if (httpRequest.body() == null || httpRequest.body().isBlank()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), "요청 본문은 필수입니다.", t0);
      }

      // 3) 요청 바디 파싱
      CartRequestDto.PatchQuantityDto dto
          = OM.readValue(httpRequest.body(), PatchQuantityDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 장바구니 아이템 수량 수정 요청
      PatchCartItemQuantityResponse response
          = cartApplicationService.patchItemQuantity(
              CartApiConverter.toPatchItemQuantityRequest(sub, id, dto));

      // 5) 최종 응답
      StandardResponse<PatchCartItemQuantityResponse> payload
          = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    }catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), iae.getMessage(), t0);
    }catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), "요청 본문 형식이 올바르지 않습니다.", t0);
    }catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", t0);
    }
  }
}

package com.memecommerce.cart.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.cart.api.converter.CartApiConverter;
import com.memecommerce.cart.api.dto.CartRequestDto;
import com.memecommerce.cart.api.dto.CartRequestDto.DeletedListDto;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/*
 * Lambda Function Name : delete-cart-item-adapters
 * Route Path           : DELETE /v1/carts/items
 */
public class HardDeleteCartHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private final CartApplicationServiceV1 cartApplicationService;

  public HardDeleteCartHandler(CartApplicationServiceV1 cartApplicationService) {
    this.cartApplicationService = cartApplicationService;
  }

  public HardDeleteCartHandler() {
    this(PlatformWiring.cartApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event,
      Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            t0);

      if (httpRequest.body() == null || httpRequest.body().isBlank()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), "요청 본문은 필수입니다.", t0);
      }

      CartRequestDto.DeletedListDto dto =
          OM.readValue(httpRequest.body(), DeletedListDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      cartApplicationService.hardDelete(
          CartApiConverter.toHardDeleteRequest(sub, dto.getItemIdList()));

      return ApiSuccessResponses.ok(
          "장바구니 아이템 삭제에 성공했습니다.",
          t0,
          context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), iae.getMessage(), t0);
    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), "요청 본문 형식이 올바르지 않습니다.", t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", t0);
    }
  }
}

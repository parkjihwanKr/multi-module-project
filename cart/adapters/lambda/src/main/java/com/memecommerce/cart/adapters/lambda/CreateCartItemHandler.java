package com.memecommerce.cart.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.cart.api.converter.CartApiConverter;
import com.memecommerce.cart.api.dto.CartRequestDto;
import com.memecommerce.cart.api.dto.CartRequestDto.CreateOneDto;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.usecase.response.CreateCartItemResponse;
import com.memecommerce.cart.wiring.CartWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

/*
 * Lambda Function Name : create-cart-item-adapters
 * Route Path           : POST /v1/carts/items
 * */
public class CreateCartItemHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CartApplicationServiceV1 applicationService;

  public CreateCartItemHandler(CartApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public CreateCartItemHandler() {
    this(CartWiring.applicationService());
  }

  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      if (httpRequest.body() == null || httpRequest.body().isBlank()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), "요청 본문은 필수입니다.", startedAtNanos);
      }

      // 1) 요청 바디 파싱
      CartRequestDto.CreateOneDto dto = MAPPER.readValue(httpRequest.body(), CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);

      CreateCartItemResponse response =
          applicationService.createItem(CartApiConverter.toCreateItemRequest(sub, dto));
      StandardResponse<CreateCartItemResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), "요청 본문 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", startedAtNanos);
    }
  }
}

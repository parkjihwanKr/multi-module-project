package com.memecommerce.order.adapters.lambda.create;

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
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.response.CreateOrderFromCartResponse;
import com.memecommerce.order.wiring.create.CreateOrderWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : create-order-from-cart-adapters
 * Route Path : POST /v1/orders/from-cart
 */
@Slf4j
public class CreateOrderFromCartHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CheckoutOrderApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  public CreateOrderFromCartHandler(CheckoutOrderApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public CreateOrderFromCartHandler() {
    this(CreateOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 필요합니다.", startedAtNanos);
      }

      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String idempotencyKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      OrderRequestDto.CreateFromCartDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.CreateFromCartDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      CreateOrderFromCartResponse response =
          applicationService.createFromCart(
              OrderApiConverter.toCreateFromCartRequest(dto, sub, idempotencyKey));

      return ApiSuccessResponses.ok(
          StandardResponse.ok(response),
          startedAtNanos,
          (context == null ? null : context.getAwsRequestId()));

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.INVALID_JSON.getCode(), "Request body is not valid JSON.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("create order from cart error", exception);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Temporary server error.", startedAtNanos);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}

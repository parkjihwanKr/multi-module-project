package com.memecommerce.order.adapters.lambda.create;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.response.CreateOrderFromCartResponse;
import com.memecommerce.order.wiring.create.CreateOrderWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : create-order-from-cart-adapters
 * Route Path : POST /v1/orders/from-cart
 */
@Slf4j
public class CreateOrderFromCartHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CheckoutOrderApplicationServiceV1 applicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  public CreateOrderFromCartHandler(
      CheckoutOrderApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  public CreateOrderFromCartHandler() {
    this(CreateOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 필요합니다.", t0);
    }

    try {
      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String idempotencyKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      OrderRequestDto.CreateFromCartDto dto =
          OM.readValue(request.body(), OrderRequestDto.CreateFromCartDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      CreateOrderFromCartResponse response =
          applicationService.createFromCart(
              OrderApiConverter.toCreateFromCartRequest(dto, sub, idempotencyKey));

      return ApiSuccessResponses.ok(
          StandardResponse.ok(response), t0, context.getAwsRequestId());

    } catch (JsonProcessingException jsonError) {
      return ApiErrorResponses.badRequest(
          ErrorCode.INVALID_JSON.getCode(), "Request body is not valid JSON.", t0);
    } catch (IllegalArgumentException badRequest) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), badRequest.getMessage(), t0);
    } catch (BusinessException domainError) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(domainError.getErrorCode()),
          domainError.getErrorCode(),
          domainError.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("create order from cart error", e);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Temporary server error.", t0);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}

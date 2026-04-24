package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.platform.adapters.core.http.HttpHeaders;
import com.memecommerce.platform.adapters.core.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : prepare-order-handler
 * Route Path : POST /v1/orders/prepare
 */
@Slf4j
public class PrepareOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final OrderApplicationServiceV2 orderApplicationService;

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  public PrepareOrderHandler(OrderApplicationServiceV2 orderApplicationService) {
    this.orderApplicationService = orderApplicationService;
  }

  public PrepareOrderHandler() {
    this(PlatformWiring.orderApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "유효한 사용자 정보가 없습니다.", t0);
    }

    try {
      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String uuidIdemKey = IdempotencyKeyValidator.requireValid(rawIdemKey);

      OrderRequestDto.PrepareDto dto =
          OM.readValue(request.body(), OrderRequestDto.PrepareDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      PrepareOrderResponse response =
          orderApplicationService.prepare(OrderApiConverter.toPrepareRequest(dto, sub, uuidIdemKey));

      StandardResponse<PrepareOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 JSON 형식이 올바르지 않습니다.", t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", iae.getMessage(), t0);
    } catch (DomainException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("prepare order error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}

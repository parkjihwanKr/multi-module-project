package com.memecommerce.order.adapters.lambda.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.wiring.prepare.PrepareOrderWiring;
import com.memecommerce.order.wiring.prepare.ProductOrderQueueWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : prepare-order-line-handler
 * Route Path : POST /v2/orders/prepare
 */
@Slf4j
public class PrepareOrderLineHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PrepareOrderApplicationServiceV1 applicationService;
  private final Supplier<ProductOrderQueuePort> queueSupplier;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Set<String> SUPPORTED_TARGET_TYPES =
      Set.of("PRODUCT", "EMOJI", "MEME_EMOJI");

  public PrepareOrderLineHandler(PrepareOrderApplicationServiceV1 applicationService) {
    this(applicationService, ProductOrderQueueWiring::queue);
  }

  public PrepareOrderLineHandler(
      PrepareOrderApplicationServiceV1 applicationService,
      Supplier<ProductOrderQueuePort> queueSupplier) {
    this.applicationService = applicationService;
    this.queueSupplier = queueSupplier;
  }

  public PrepareOrderLineHandler() {
    this(PrepareOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
          t0);
    }

    try {
      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String uuidIdemKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      OrderRequestDto.PrepareLineDto dto =
          OM.readValue(request.body(), OrderRequestDto.PrepareLineDto.class);

      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      dto.getItems().forEach(item -> validateSupportedOrderType(item.getTargetType()));

      if (dto.getItems().size() == 1
          && "PRODUCT"
              .equals(dto.getItems().get(0).getTargetType().trim().toUpperCase(Locale.ROOT))) {
        return new EnqueueProductOrderHandler(queueSupplier.get()).handleRequest(event, context);
      }

      PrepareOrderLineResponse response =
          applicationService.prepareLine(
              OrderApiConverter.toPrepareLineRequest(dto, sub, uuidIdemKey));

      StandardResponse<PrepareOrderLineResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(de.getStatus(), de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      log.error("prepare order error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private static void validateSupportedOrderType(String targetType) {
    String normalized = targetType == null ? "" : targetType.trim().toUpperCase().replace('-', '_');
    if (!SUPPORTED_TARGET_TYPES.contains(normalized)) {
      throw new IllegalArgumentException("지원하지 않는 주문 대상 유형입니다: " + targetType);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}

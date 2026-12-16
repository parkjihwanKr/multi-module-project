package com.memecommerce.order.adapters.lambda.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.ProductOrderQueueApplicationServiceV1;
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
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.lambda.http.response.WebResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Locale;
import java.util.Objects;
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
  private final Supplier<ProductOrderQueueApplicationServiceV1> intakeSupplier;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final Set<String> SUPPORTED_TARGET_TYPES =
      Set.of("PRODUCT", "EMOJI", "MEME_EMOJI");

  public PrepareOrderLineHandler(PrepareOrderApplicationServiceV1 applicationService) {
    this(applicationService, ProductOrderQueueWiring::intake);
  }

  public PrepareOrderLineHandler(
      PrepareOrderApplicationServiceV1 applicationService,
      Supplier<ProductOrderQueueApplicationServiceV1> intakeSupplier) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
    this.intakeSupplier = intakeSupplier;
  }

  public PrepareOrderLineHandler() {
    this(PrepareOrderWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String uuidIdemKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      OrderRequestDto.PrepareLineDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.PrepareLineDto.class);

      if (dto == null)
        return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 본문이 필요합니다.", startedAtNanos);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      dto.getItems().forEach(item -> validateSupportedOrderType(item.getTargetType()));

      String requestBody = MAPPER.writeValueAsString(dto);
      var input = OrderApiConverter.toPrepareLineRequest(dto, sub, uuidIdemKey, requestBody);
      if (dto.getItems().size() == 1
          && "PRODUCT"
              .equals(dto.getItems().get(0).getTargetType().trim().toUpperCase(Locale.ROOT))) {
        var status = intakeSupplier.get().enqueue(input);
        if ("SUBMITTING".equals(status.status()) || "PUBLISH_FAILED".equals(status.status()))
          return ApiErrorResponses.conflict(
              "QUEUE_SUBMITTING", "접수 처리 중입니다. 같은 키로 재시도하세요.", startedAtNanos);
        return GatewayResponsesV2.toGateway(
            WebResponses.accepted(
                StandardResponse.accepted(status),
                startedAtNanos,
                (context == null ? null : context.getAwsRequestId())));
      }

      PrepareOrderLineResponse response = applicationService.prepareLine(input);

      StandardResponse<PrepareOrderLineResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));

    } catch (BusinessException exception) {
      log.warn("주문 라인 준비 실패 code={}", exception.getErrorCode());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 JSON 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (CustomException exception) {
      log.warn("주문 요청 검증 실패 code={}", exception.getErrorCode());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (Exception exception) {
      log.error("prepare order error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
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

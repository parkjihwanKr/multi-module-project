package com.memecommerce.order.adapters.lambda.prepare;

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
import com.memecommerce.order.contract.app.ProductOrderQueueApplicationServiceV1;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.wiring.prepare.ProductOrderQueueWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.lambda.http.response.WebResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/* POST /v2/orders/prepare 의 단일 PRODUCT 요청을 FIFO에 접수한다. */
@Slf4j
public final class EnqueueProductOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private final ProductOrderQueueApplicationServiceV1 applicationService;

  public EnqueueProductOrderHandler() {
    this(ProductOrderQueueWiring.intake());
  }

  public EnqueueProductOrderHandler(ProductOrderQueueApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("FORBIDDEN", "로그인이 필요합니다.", startedAtNanos);
      String key =
          IdempotencyKeyValidator.requireValidRaw(
              HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER));
      OrderRequestDto.PrepareLineDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.PrepareLineDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      if (dto.getItems().size() != 1
          || !"PRODUCT"
              .equals(dto.getItems().get(0).getTargetType().trim().toUpperCase(Locale.ROOT)))
        return ApiErrorResponses.badRequest(
            "PRODUCT_ONLY", "상품 한 종류만 대기열에 접수할 수 있습니다.", startedAtNanos);

      // 1) 접수 전에 기존 주문 입력 규칙을 검증한다.
      String requestBody = MAPPER.writeValueAsString(dto);
      PrepareOrderLineRequest input =
          OrderApiConverter.toPrepareLineRequest(dto, sub, key, requestBody);
      String productId = dto.getItems().get(0).getTargetId();
      QueuedProductOrderStatus status = applicationService.enqueue(input);
      if ("SUBMITTING".equals(status.status()) || "PUBLISH_FAILED".equals(status.status()))
        return ApiErrorResponses.conflict(
            "QUEUE_SUBMITTING", "접수 처리 중입니다. 같은 키로 재시도하세요.", startedAtNanos);
      log.info(
          "event=order_queue_intake_accepted requestId={} productId={} status={} elapsedMs={}",
          status.requestId(),
          productId,
          status.status(),
          (System.nanoTime() - startedAtNanos) / 1_000_000);
      return GatewayResponsesV2.toGateway(
          WebResponses.accepted(
              StandardResponse.accepted(status),
              startedAtNanos,
              (context == null ? null : context.getAwsRequestId())));
    } catch (BusinessException exception) {
      log.warn("상품 주문 접수 실패 code={}", exception.getErrorCode());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 JSON 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (CustomException exception) {
      log.warn("주문 요청 검증 실패 code={}", exception.getErrorCode());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (Exception exception) {
      log.error("product order queue intake failed", exception);
      return ApiErrorResponses.serverError(
          "QUEUE_ERROR", "주문 접수에 실패했습니다. 같은 키로 재시도하세요.", startedAtNanos);
    }
  }
}

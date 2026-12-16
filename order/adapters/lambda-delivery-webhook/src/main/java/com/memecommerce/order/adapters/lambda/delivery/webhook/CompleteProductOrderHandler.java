package com.memecommerce.order.adapters.lambda.delivery.webhook;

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
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.port.delivery.service.CompleteProductOrderServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;
import com.memecommerce.order.wiring.delivery.OrderDeliveryWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Lambda Func name: complete-product-order-adapters.
 *
 * <p>배송사 webhook 인증은 API Gateway의 webhook authorizer에서 처리한다.
 */
@Slf4j
public class CompleteProductOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private final CompleteProductOrderServiceV1 applicationService;

  public CompleteProductOrderHandler(CompleteProductOrderServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public CompleteProductOrderHandler() {
    this(OrderDeliveryWiring.completeProductOrderService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);
      String idempotencyKey =
          IdempotencyKeyValidator.requireValidRaw(
              HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER));
      String orderId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("id");
      if (orderId == null || orderId.isBlank()) {
        return ApiErrorResponses.badRequest("BAD_REQUEST", "orderId는 필수입니다.", startedAtNanos);
      }
      OrderRequestDto.CompleteProductOrderWebhookDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.CompleteProductOrderWebhookDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      CompleteProductOrderResult response =
          applicationService.complete(
              CompleteProductOrderCommand.of(
                  orderId,
                  idempotencyKey,
                  dto.getCarrierCode(),
                  dto.getTrackingNumber(),
                  dto.getProviderEventId(),
                  Instant.parse(dto.getOccurredAt())));
      StandardResponse<CompleteProductOrderResult> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 본문 JSON을 파싱할 수 없습니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("CompleteProductOrderHandler server error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}

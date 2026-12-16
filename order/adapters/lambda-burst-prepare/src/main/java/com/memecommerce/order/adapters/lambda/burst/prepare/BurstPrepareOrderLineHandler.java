package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.BurstPrepareEmojiItemDto;
import com.memecommerce.order.api.dto.OrderRequestDto.BurstPrepareProductDto;
import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.EnqueueEmojiItemOrderUseCase;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.wiring.burst.prepare.BurstPrepareOrderLineWiring;
import com.memecommerce.order.wiring.burst.prepare.OrderBurstJsonMapper;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.lambda.http.response.WebResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;

// Route Path : POST /v2/orders/burst/prepare
@Slf4j
public final class BurstPrepareOrderLineHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER =
      OrderBurstJsonMapper.initialize("BurstPrepareOrderLineHandler");
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private final BurstPrepareProductOrderApplicationServiceV1 productOrders;
  private final EnqueueEmojiItemOrderUseCase emojiOrders;

  public BurstPrepareOrderLineHandler() {
    this(BurstPrepareOrderLineWiring.productOrders(),
        BurstPrepareOrderLineWiring.emojiIntake());
  }

  public BurstPrepareOrderLineHandler(
      BurstPrepareProductOrderApplicationServiceV1 productOrders,
      EnqueueEmojiItemOrderUseCase emojiOrders) {
    this.productOrders = productOrders;
    this.emojiOrders = emojiOrders;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    Duration duration =
        Duration.ofMillis(
            context == null ? 29000 : Math.max(0, context.getRemainingTimeInMillis() - 1000));

    try (var budget = ExecutionBudget.start(duration)) {
      // 1) 사용자 조회
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("FORBIDDEN", "로그인이 필요합니다.", startedAtNanos);

      // 2) 기본 파라미터 조회 및 RequestDto 검증
      String key =
          IdempotencyKeyValidator.requireValidRaw(
              HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER));
      if (!(MAPPER.readTree(request.body()) instanceof ObjectNode body)) {
        throw new IllegalArgumentException("주문 요청 본문은 JSON 객체여야 합니다.");
      }
      String targetType = body.path("targetType").asText(body.hasNonNull("productId") ? "PRODUCT" : "");
      QueueStatus status = switch (targetType) {
        case "PRODUCT" -> enqueueProduct(body, sub, key);
        case "EMOJI", "MEME_EMOJI" -> enqueueEmojiItem(body, sub, key);
        default -> throw new IllegalArgumentException("지원하지 않는 주문 대상 유형입니다.");
      };
      if ("SUBMITTING".equals(status.status()) || "PUBLISH_FAILED".equals(status.status()))
        return ApiErrorResponses.conflict(
            "QUEUE_SUBMITTING", "접수 처리 중입니다. 같은 키로 재시도하세요.", startedAtNanos);
      log.info(
          "event=order_queue_intake_accepted requestId={} targetType={} status={} elapsedMs={}",
          status.requestId(),
          targetType,
          status.status(),
          (System.nanoTime() - startedAtNanos) / 1_000_000);

      return GatewayResponsesV2.toGateway(
          WebResponses.accepted(
              StandardResponse.accepted(status),
              startedAtNanos,
              (context == null ? null : context.getAwsRequestId())));
    } catch (RetryDeferredException exception) {
      return ApiErrorResponses.customError(
          503, "QUEUE_RETRY_WAIT", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (BusinessException exception) {
      log.warn("burst 주문 접수 실패 code={}", exception.getErrorCode());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 JSON 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (InvalidBurstRequest exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (Exception exception) {
      log.error("burst order queue intake failed", exception);
      return ApiErrorResponses.serverError(
          "QUEUE_ERROR", "주문 접수에 실패했습니다. 같은 키로 재시도하세요.", startedAtNanos);
    }
  }
  private QueueStatus enqueueProduct(ObjectNode body, String sub, String key)
      throws JsonProcessingException {
    if (productOrders == null) {
      throw new IllegalArgumentException("현재 배포에서는 상품 폭주 주문을 접수할 수 없습니다.");
    }
    normalizeTargetId(body, "productId", "emojiItemId");
    var dto = validated(MAPPER.treeToValue(body, BurstPrepareProductDto.class));
    var status = productOrders.enqueue(toRequest(OrderApiConverter.toBurstPrepareLineDto(dto), sub, key));
    return new QueueStatus(status.requestId(), status.status(), status.orderId(), status.errorCode());
  }

  private QueueStatus enqueueEmojiItem(ObjectNode body, String sub, String key)
      throws JsonProcessingException {
    if (emojiOrders == null) {
      throw new IllegalArgumentException("현재 배포에서는 이모지 아이템 폭주 주문을 접수할 수 없습니다.");
    }
    normalizeTargetId(body, "emojiItemId", "productId");
    var dto = validated(MAPPER.treeToValue(body, BurstPrepareEmojiItemDto.class));
    var status = emojiOrders.enqueue(toRequest(OrderApiConverter.toBurstPrepareEmojiItemLineDto(dto), sub, key));
    return new QueueStatus(status.requestId(), status.status(), status.orderId(), status.errorCode());
  }

  private static void normalizeTargetId(ObjectNode body, String expectedKey, String otherKey) {
    var targetId = body.remove("targetId");
    if (body.hasNonNull(otherKey)
        || (targetId != null && body.hasNonNull(expectedKey) && !targetId.equals(body.get(expectedKey)))) {
      throw new IllegalArgumentException("주문 대상 ID가 주문 유형과 일치하지 않습니다.");
    }
    if (targetId != null) {
      body.set(expectedKey, targetId);
    }
  }

  private static <T> T validated(T dto) {
    var violations = VALIDATOR.validate(dto);
    if (!violations.isEmpty()) {
      throw new InvalidBurstRequest(ValidationMessages.joinMessages(violations));
    }
    return dto;
  }

  private static PrepareOrderLineRequest toRequest(OrderRequestDto.PrepareLineDto dto, String sub, String key)
      throws JsonProcessingException {
    return OrderApiConverter.toPrepareLineRequest(dto, sub, key, MAPPER.writeValueAsString(dto));
  }

  private record QueueStatus(String requestId, String status, String orderId, String errorCode) {}

  private static final class InvalidBurstRequest extends RuntimeException {
    private InvalidBurstRequest(String message) {
      super(message);
    }
  }
}

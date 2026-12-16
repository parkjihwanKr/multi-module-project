package com.memecommerce.order.adapters.lambda.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.ProductOrderQueueApplicationServiceV1;
import com.memecommerce.order.wiring.prepare.ProductOrderQueueWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/* Route Path : GET /v2/orders/prepare/queue/{id} */
@Slf4j
public final class GetQueuedProductOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductOrderQueueApplicationServiceV1 applicationService;

  public GetQueuedProductOrderHandler() {
    this(ProductOrderQueueWiring.intake());
  }

  public GetQueuedProductOrderHandler(ProductOrderQueueApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      String sub = AuthClaims.extractSub(new ApiGwV2RequestAdapter(event));
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("FORBIDDEN", "로그인이 필요합니다.", startedAtNanos);
      String requestId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("id");
      if (requestId == null || requestId.isBlank()) {
        throw new IllegalArgumentException("주문 접수 ID는 필수입니다.");
      }
      UUID.fromString(requestId);
      return applicationService
          .getStatus(requestId, sub)
          .map(
              status ->
                  ApiSuccessResponses.ok(
                      StandardResponse.ok(status),
                      startedAtNanos,
                      (context == null ? null : context.getAwsRequestId())))
          .orElseGet(
              () -> ApiErrorResponses.notFound("NOT_FOUND", "주문 접수 내역이 없습니다.", startedAtNanos));
    } catch (BusinessException exception) {
      log.warn("상품 주문 접수 조회 실패 code={}", exception.getErrorCode());
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          "BAD_REQUEST", "requestId 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("product order applicationService status failed", exception);
      return ApiErrorResponses.serverError("QUEUE_ERROR", "주문 접수 상태를 조회할 수 없습니다.", startedAtNanos);
    }
  }
}

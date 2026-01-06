package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.app.service.OrderApplicationServiceV2;
import com.memecommerce.order.app.usecase.command.CreateOrderCommand;
import com.memecommerce.order.app.usecase.result.CreateOrderResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// Lambda Func name : orders-api-create
// Route Path : POST /v1/orders/one
@Slf4j
public class CreateOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final OrderApplicationServiceV2 orderApplicationService
      = OrderPorts.orderApplicationService();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  static {
    try {
      VALIDATOR.getConstraintsForClass(OrderRequestDto.CreateOneDto.class);
    } catch (Exception e) {
      log.warn("Validator warm-up failed for CreateOneDto", e);
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) sub 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

    String orderId = null;
    String idempotencyKey = null;
    String productId = null;
    String paymentKey = null;

    try {
      // 2) OrderRequestDto 정합성 확인
      OrderRequestDto.CreateOneDto dto =
          OM.readValue(request.body(), OrderRequestDto.CreateOneDto.class);

      orderId = dto.getOrderId();
      idempotencyKey = dto.getIdempotencyKey();
      productId = dto.getProductId();
      paymentKey = dto.getPaymentKey();

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 3) ApplicationService에게 전체 create 유스케이스 위임
      CreateOrderResult order
          = orderApplicationService.create(OrderApiConverter.toCreateCommand(dto, sub));

      // 4) Order 응답 뷰 구성
      StandardResponse<OrderView> payload = StandardResponse.ok(
          OrderView.toView(
              order.getOrderId(), order.getProductId(), order.getQuantity(),
              order.getProductOwnerSub(), order.getOrderedSub(),
              order.getIdempotencyKey(), order.getOrderStatus())
      );

      // 5) 응답 반환
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (JsonProcessingException jpe) {
      log.warn("CreateOrderHandler JSON parse error reqId={} sub={}",
          context.getAwsRequestId(), sub, jpe);
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON 파싱 오류", t0);
    } catch (IllegalArgumentException iae) {
      log.warn("CreateOrderHandler bad request reqId={} sub={} orderId={} idemKey={} productId={}: {}",
          context.getAwsRequestId(), sub,
          safe(orderId), safe(idempotencyKey), safe(productId),
          iae.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (DomainException de) {
      int status = DomainErrorHttpMapper.toStatusCode(de.getErrorCode());
      log.warn("CreateOrderHandler domain error reqId={} sub={} orderId={} idemKey={} productId={} code={} msg={}",
          context.getAwsRequestId(), sub,
          safe(orderId), safe(idempotencyKey), safe(productId),
          de.getErrorCode(), de.getMessage());
      return ApiErrorResponses.customError(status, de.getErrorCode(), de.getMessage(), t0);

    } catch (ConditionalCheckFailedException ccfe) {
      log.warn("CreateOrderHandler idempotency conflict reqId={} sub={} orderId={} idemKey={} productId={} paymentKey={}",
          context.getAwsRequestId(), sub,
          safe(orderId), safe(idempotencyKey), safe(productId), safe(paymentKey), ccfe);
      return ApiErrorResponses.conflict(
          "ORDER_ALREADY_PROCESSED", "이미 처리된 주문 요청입니다.", t0);
    } catch (Exception e) {
      log.error("CreateOrderHandler server error reqId={} sub={} orderId={} idemKey={} productId={} paymentKey={}",
          context.getAwsRequestId(), sub,
          safe(orderId), safe(idempotencyKey), safe(productId), safe(paymentKey),
          e);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }

  private static String safe(String v) {
    return v == null || v.isBlank() ? "-" : v;
  }
}

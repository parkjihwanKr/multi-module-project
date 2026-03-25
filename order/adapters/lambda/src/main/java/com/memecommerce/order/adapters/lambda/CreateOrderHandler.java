package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : orders-adapters-create
// Route Path : POST /v1/orders/one
@Slf4j
@Deprecated(since = "2026-01-24", forRemoval = true)
public class CreateOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    return null;
  }
//
//  private static final OrderApplicationServiceV2 orderApplicationService
//      = OrderWiring.orderApplicationService();
//
//  private static final Validator VALIDATOR =
//      Validation.buildDefaultValidatorFactory().getValidator();
//
//  private static final ObjectMapper OM = JsonMapper.builder()
//      .serializationInclusion(JsonInclude.Include.NON_NULL)
//      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
//      .build().registerModule(new JavaTimeModule());
//
//  static {
//    try {
//      VALIDATOR.getConstraintsForClass(OrderRequestDto.CreateOneDto.class);
//    } catch (Exception e) {
//      log.warn("Validator warm-up failed for CreateOneDto", e);
//    }
//  }
//
//  @Override
//  public APIGatewayV2HTTPResponse handleRequest(
//      APIGatewayV2HTTPEvent event, Context context) {
//    // 1) sub 검증
//    long t0 = System.nanoTime();
//    var request = new ApiGwV2RequestAdapter(event);
//
//    String sub = AuthClaims.extractSub(request);
//    if (sub == null || sub.isBlank())
//      return ApiErrorResponses.forbidden(
//          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);
//
//    String orderId = null;
//    String idempotencyKey = null;
//    String productId = null;
//    String paymentKey = null;
//
//    try {
//      // 2) OrderRequestDto 정합성 확인
//      OrderRequestDto.CreateOneDto dto =
//          OM.readValue(request.body(), OrderRequestDto.CreateOneDto.class);
//
//      orderId = dto.getOrderId();
//      idempotencyKey = dto.getIdempotencyKey();
//      productId = dto.getProductId();
//      paymentKey = dto.getPaymentKey();
//
//      var violations = VALIDATOR.validate(dto);
//      if (!violations.isEmpty())
//        return ApiErrorResponses.badRequest(
//            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
//
//      // 3) ApplicationService에게 전체 create 유스케이스 위임
//      CreateOrderResult order
//          = orderApplicationService.create(OrderApiConverter.toCreateCommand(dto, sub));
//
//      // 4) Order 응답 뷰 구성
//      StandardResponse<OrderView> payload = StandardResponse.ok(
//          OrderView.toView(
//              order.getOrderId(), order.getProductId(), order.getQuantity(),
//              order.getProductOwnerSub(), order.getOrderedSub(),
//              order.getIdempotencyKey(), order.getOrderStatus())
//      );
//
//      // 5) 응답 반환
//      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
//    } catch (JsonProcessingException jpe) {
//      log.warn("CreateOrderHandler JSON parse error reqId={} sub={}",
//          context.getAwsRequestId(), sub, jpe);
//      return ApiErrorResponses.badRequest(
//          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON 파싱 오류", t0);
//    } catch (IllegalArgumentException iae) {
//      log.warn("CreateOrderHandler bad request reqId={} sub={} orderId={} idemKey={} productId={}: {}",
//          context.getAwsRequestId(), sub,
//          safe(orderId), safe(idempotencyKey), safe(productId),
//          iae.getMessage());
//      return ApiErrorResponses.badRequest(
//          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
//    } catch (DomainException be) {
//      int status = DomainErrorHttpMapper.toStatusCode(be.getErrorCode());
//      log.warn("CreateOrderHandler domain error reqId={} sub={} orderId={} idemKey={} productId={} code={} msg={}",
//          context.getAwsRequestId(), sub,
//          safe(orderId), safe(idempotencyKey), safe(productId),
//          be.getErrorCode(), be.getMessage());
//      return ApiErrorResponses.customError(status, be.getErrorCode(), be.getMessage(), t0);
//
//    } catch (ConditionalCheckFailedException ccfe) {
//      log.warn("CreateOrderHandler idempotency conflict reqId={} sub={} orderId={} idemKey={} productId={} paymentKey={}",
//          context.getAwsRequestId(), sub,
//          safe(orderId), safe(idempotencyKey), safe(productId), safe(paymentKey), ccfe);
//      return ApiErrorResponses.conflict(
//          "ORDER_ALREADY_PROCESSED", "이미 처리된 주문 요청입니다.", t0);
//    } catch (Exception e) {
//      log.error("CreateOrderHandler server error reqId={} sub={} orderId={} idemKey={} productId={} paymentKey={}",
//          context.getAwsRequestId(), sub,
//          safe(orderId), safe(idempotencyKey), safe(productId), safe(paymentKey),
//          e);
//      return ApiErrorResponses.serverError(
//          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
//    }
//  }
//
//  private static String safe(String v) {
//    return v == null || v.isBlank() ? "-" : v;
//  }
}

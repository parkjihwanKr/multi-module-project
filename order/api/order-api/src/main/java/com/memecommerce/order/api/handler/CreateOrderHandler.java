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
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import com.memecommerce.user.port.service.UserServiceV1;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

// Route Path : POST /v1/orders
@Slf4j
public class CreateOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserServiceFactory.fromEnv();
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final OrderServiceV1 orderService = OrderPorts.orderService();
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
    // 1) 전체 시간 기록 및 reqeust body, parameter 분리를 위한 처리
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

    try {
      // 3) OrderRequestDto 정합성 확인
      OrderRequestDto.CreateOneDto dto
          = OM.readValue(request.body(), OrderRequestDto.CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 주문한 사람, 상품이 존재하는지? -> orderedProduct에 ON_SALE 상태인지 확인
      String orderNickname = userService.getNickname(sub);
      Product orderedProduct = productService.findOnSaleById(dto.getProductId());

      // 5) 주문 멱등성키 검증 후, 생성 및 SQS 주문 큐 메세지 발송
      Order order = orderService.createOne(
          OrderApiConverter.toCreateSpec(dto, orderNickname, orderedProduct));

      // 6) 주문 뷰 생성,  응답 구성
      StandardResponse<OrderView> payload
          = StandardResponse.ok(OrderView.toView(
              order.getId(), order.getProductId(), order.getQuantity(),
              order.getProductOwnerNickname(), order.getOrderedNickname(),
              order.getIdempotencyKey(), order.getStatus().getCode()));
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON 파싱 오류", t0);
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (OrderCustomException | UserCustomException | ProductCustomException ce) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(ce.getErrorCode()),
          ce.getErrorCode(), ce.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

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
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.infra.order.factory.OrderServiceFactory;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CreateOneDto;
import com.memecommerce.order.api.dto.OrderView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Route Path : POST /v1/orders/{orderId}
@Slf4j
public class CreateOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserServiceFactory.fromEnv();
  private static final ProductServiceV1 productService = ProductServiceFactory.fromEnv();
  private static final OrderServiceV1 orderService = OrderServiceFactory.fromEnv();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  static  {
    try {
      VALIDATOR.getConstraintsForClass(OrderRequestDto.CreateOneDto.class);
    } catch (Exception e) {
      log.info(e.getMessage());
    }
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) 전체 시간 기록 및 reqeust body, parameter 분리를 위한 처리
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          "UNAUTHORIZED", "인증 정보가 없습니다.", t0);
    }
    try {
      // 3) 주문한 사람, 상품이 존재하는지? -> orderedProduct에 ON_SALE 상태인지 확인
      String orderNickname = userService.getNickname(sub);
      String productId = Optional.ofNullable(request.pathParam("productId"))
          .map(String::trim)
          .orElse("");
      if (productId.isEmpty())
        return ApiErrorResponses.badRequest(
            "BAD_REQUEST", "productId path parameter가 비어 있습니다.", t0);
      Product orderedProduct = productService.findOnSaleById(productId);

      // 4) OrderRequestDto 정합성 확인
      CreateOneDto dto = OM.readValue(request.body(), CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);

      // 5) 주문 생성
      Order order = orderService.createOne(
          OrderApiConverter.toCreateSpec(dto, orderNickname, orderedProduct));

      // 6) 주문 뷰 생성
      OrderView view = OrderView.toView(
          order.getId(), order.getProductId(), order.getQuantity(),
          order.getProductOwnerNickname(), order.getOrderedNickname(),
          order.getIdempotencyKey(), order.getStatus().getCode());

      // 7) 응답 구성
      ObjectNode payload = OM.createObjectNode();
      payload.put("ok", true);
      payload.put("sub", sub);
      payload.set("order", OM.valueToTree(view));

      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | NullPointerException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
    } catch (IllegalStateException ise) {
      log.error("state error", ise);
      return ApiErrorResponses.serverError("SERVER-ERROR", ise.getMessage(), t0);
    } catch (RuntimeException re) {
      log.error("runtime", re);
      return ApiErrorResponses.serverError("SERVER-ERROR", re.getMessage(), t0);
    } catch (Exception e) {
      log.error("create order error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;
    return claims.get("sub").toString();
  }

  private static String joinMessages(
      Set<ConstraintViolation<OrderRequestDto.CreateOneDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}

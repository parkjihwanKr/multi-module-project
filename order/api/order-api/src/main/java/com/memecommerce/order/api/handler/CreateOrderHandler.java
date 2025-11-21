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
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.service.OrderServiceV1;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.infra.order.factory.OrderServiceFactory;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CreateOneDto;
import com.memecommerce.order.api.dto.OrderView;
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
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SqsException;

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

  private static final SqsClient SQS = SqsClient.create();
  private static final String ORDER_QUEUE_URL = Optional
      .ofNullable(System.getenv("ORDER_QUEUE_URL"))
      .orElse("");

  // path parameter : product/{productId}/order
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
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    String sub = extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          "UNAUTHORIZED", "인증 정보가 없습니다.", t0);
    }
    try {
      String orderNickname = userService.getNickname(sub);
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("productId")).map(String::trim).orElse("");

      if (productId.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "BAD_REQUEST", "productId path parameter가 비어 있습니다.", t0);
      }
      Product orderedProduct = productService.findById(productId);
      // jpe 발생 가능성
      CreateOneDto dto = OM.readValue(request.body(), CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }
      if(orderedProduct.getQuantity() < orderedProduct.getQuantity())
        throw new IllegalArgumentException("요청하신 상품의 수량은 현재 재고량보다 많습니다.");

      Order order = orderService.createOne(
          OrderApiConverter.toCreateSpec(dto, orderNickname, orderedProduct));
      OrderView view = OrderView.toView(
          order.getId(), order.getProductId(), order.getQuantity(),
          order.getProductOwnerNickname(), order.getOrderedNickname());

      if (ORDER_QUEUE_URL != null && !ORDER_QUEUE_URL.isBlank()) {
        String clientToken = java.util.UUID.randomUUID().toString();

        // 전송 메시지(이벤트) 스키마 예시
        ObjectNode msg = OM.createObjectNode();
        msg.put("v", 1);
        msg.put("type", "ORDER_CREATED");   // 이벤트 타입(선택)
        msg.put("clientToken", clientToken);

        ObjectNode body = msg.putObject("body");
        body.put("orderId", order.getId());
        body.put("productId", order.getProductId());
        body.put("quantity", order.getQuantity());
        body.put("orderedNickname", order.getOrderedNickname());
        body.put("productOwnerNickname", order.getProductOwnerNickname());
        // 필요 시 금액/통화 스냅샷 등 추가
        // body.put("unitPrice", orderedProduct.getPrice());
        // body.put("currency", "KRW");

        ObjectNode trace = msg.putObject("trace");
        trace.put("requestId", context.getAwsRequestId());
        trace.put("ts", System.currentTimeMillis());

        SendMessageRequest.Builder sb = SendMessageRequest.builder()
            .queueUrl(ORDER_QUEUE_URL)
            .messageBody(msg.toString());

        // FIFO 큐면 그룹/중복키 설정
        if (ORDER_QUEUE_URL.endsWith(".fifo")) {
          sb = sb.messageGroupId(order.getProductId())   // 같은 상품 직렬화
              .messageDeduplicationId(clientToken);   // 멱등
        }

        SQS.sendMessage(sb.build());
      } else {
        log.warn("ORDER_QUEUE_URL is blank; skip SQS publish");
      }

      ObjectNode payload = OM.createObjectNode();
      payload.put("ok", true);
      payload.put("sub", sub);
      payload.set("order", OM.valueToTree(view));

      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | NullPointerException e) {
      log.warn("bad request: {}", e.toString());
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (SqsException se) {
      log.warn("Sqs exception: {}", se.toString());
      return ApiErrorResponses.badRequest(
          se.awsErrorDetails() != null
              ? se.awsErrorDetails().errorCode() : "SQS-ERROR",
          se.getMessage(), t0);
    } catch (RuntimeException re) {
      // 인증/권한성 오류가 여기로 들어오는 케이스 방지용
      log.warn("runtime: {}", re.toString());
      return ApiErrorResponses.forbidden("UNAUTHORIZED", re.getMessage(), t0);
    } catch (JsonProcessingException jpe) {
      log.warn("jpe error: {}", jpe.toString());
      return ApiErrorResponses.badRequest(
          "INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
    } catch (Exception e) {
      log.warn("presign error: {}", e.toString());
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

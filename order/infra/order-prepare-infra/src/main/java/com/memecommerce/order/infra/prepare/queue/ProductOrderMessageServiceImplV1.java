package com.memecommerce.order.infra.prepare.queue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.service.prepare.ProductOrderMessageServiceV1;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOrderMessageServiceImplV1 implements ProductOrderMessageServiceV1 {
  private final ObjectMapper objectMapper;

  public QueuedProductOrder readMessage(String messageBody) {
    try {
      var order = objectMapper.readValue(messageBody, QueuedProductOrder.class);
      if (order == null || order.requestId() == null || order.orderedSub() == null
          || order.productId() == null || order.requestBody() == null)
        throw OrderCustomException.invalidArgument("주문 대기열 메시지의 필수 값이 없습니다.");
      return order;
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (Exception exception) {
      throw OrderCustomException.invalidArgument("주문 대기열 메시지를 읽을 수 없습니다.", exception);
    }
  }

  public PrepareOrderLineRequest toRequest(QueuedProductOrder order) {
    try {
      JsonNode body = objectMapper.readTree(order.requestBody());
      JsonNode items = body.path("items");
      if (!items.isArray() || items.size() != 1
          || !"PRODUCT".equals(text(items.get(0), "targetType"))
          || !order.productId().equals(text(items.get(0), "targetId")))
        throw OrderCustomException.invalidArgument("상품별 주문 메시지가 올바르지 않습니다.");
      JsonNode item = items.get(0);
      var requestItem = PrepareOrderLineRequest.Item.of(text(item, "targetId"), "PRODUCT",
          item.path("quantity").asLong(), new BigDecimal(text(item, "unitPrice")),
          text(item, "cartItemId"), text(item, "targetItemColor"), text(item, "targetItemSize"));
      JsonNode useProfile = body.get("useProfileShippingInfo");
      if (useProfile == null || !useProfile.isBoolean())
        throw OrderCustomException.invalidArgument("배송지 선택 값이 올바르지 않습니다.");
      return PrepareOrderLineRequest.of(order.orderedSub(), order.requestId(), List.of(requestItem),
          useProfile.booleanValue(), text(body, "recipientName"), text(body, "recipientPhoneNumber"),
          text(body, "recipientAddress"), text(body, "shippingMemo"), order.requestBody());
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (Exception exception) {
      throw OrderCustomException.invalidArgument("상품 주문 메시지 형식이 올바르지 않습니다.", exception);
    }
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    return value == null || value.isNull() ? null : value.asText();
  }
}

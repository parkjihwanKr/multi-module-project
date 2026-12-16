package com.memecommerce.order.contract.usecase.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderResponseSerializationTest {
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  void orderDetailSerializesUtcTimeAndPreciseAmountWithoutJavaTimeModule() throws Exception {
    var response = GetOrderResponse.of(
        "order-1", "PRODUCT", "product-1", 2L, "PREPARE", "request-1",
        new BigDecimal("12345678901234567890.50"),
        Instant.parse("2026-10-10T01:02:03Z"), null, null,
        null, "상품", null, null, null, null, null, null, null);

    var json = objectMapper.readTree(objectMapper.writeValueAsString(response));
    assertTrue(json.get("totalPrice").isTextual());
    assertEquals("12345678901234567890.50", json.get("totalPrice").asText());
    assertEquals("2026-10-10T01:02:03Z", json.get("createdAt").asText());
    assertTrue(json.get("paidAt").isNull());
  }

  @Test
  void checkoutKeepsAmountsAsStringsIncludingNestedItems() throws Exception {
    var item = CheckoutOrderItem.of("cart-1", "PRODUCT", "product-1", "상품", 2,
        new BigDecimal("12000.50"), new BigDecimal("24001.00"));
    var response = CreateOrderFromCartResponse.of("order-1", "request-1",
        new BigDecimal("24001.00"), "상품", "PREPARE", null,
        List.of(item.toResponseItem()));

    var json = objectMapper.readTree(objectMapper.writeValueAsString(response));
    assertEquals("24001.00", json.get("amount").asText());
    assertTrue(json.get("amount").isTextual());
    assertTrue(json.get("items").get(0).get("unitPrice").isTextual());
    assertEquals("12000.50", json.get("items").get(0).get("unitPrice").asText());
  }
}

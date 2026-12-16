package com.memecommerce.product.contract.usecase;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.product.contract.usecase.request.ProductVariantStock;
import com.memecommerce.product.contract.usecase.response.GetProductResponse;
import com.memecommerce.product.contract.usecase.response.ProductVariantStockResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProductOptionContractsTest {
  @Test
  void getProductResponseSerializesOptionsAsArraysIncludingEmptyLists() throws Exception {
    var json = new ObjectMapper();
    var response =
        GetProductResponse.builder()
            .color(List.of("BLACK", "WHITE"))
            .size(List.of("M", "L"))
            .variants(List.of(ProductVariantStockResponse.of("p#BLACK#M", "BLACK", "M", 3, 2, 5)))
            .build();
    var payload = json.readTree(json.writeValueAsString(response));
    assertEquals(json.valueToTree(List.of("BLACK", "WHITE")), payload.path("color"));
    assertEquals(json.valueToTree(List.of("M", "L")), payload.path("size"));
    assertEquals(3, payload.path("variants").get(0).path("quantity").asLong());
    assertEquals(5, payload.path("variants").get(0).path("totalQty").asLong());
    var empty = json.readTree(json.writeValueAsString(GetProductResponse.builder().build()));
    assertTrue(empty.path("color").isArray());
    assertTrue(empty.path("size").isArray());
    assertTrue(empty.path("variants").isArray());
  }

  @Test
  void variantsRejectDuplicatesNegativeFractionalAndUnlistedOptions() {
    var valid = Map.of("color", "BLACK", "size", "M", "quantity", 3);
    assertThrows(IllegalArgumentException.class, () -> parse(List.of(valid, valid), 6L));
    assertThrows(
        IllegalArgumentException.class,
        () -> parse(List.of(Map.of("color", "BLACK", "size", "M", "quantity", -1)), -1L));
    assertThrows(
        IllegalArgumentException.class,
        () -> parse(List.of(Map.of("color", "BLACK", "size", "M", "quantity", "1.5")), null));
    assertThrows(
        IllegalArgumentException.class,
        () -> parse(List.of(Map.of("color", "WHITE", "size", "M", "quantity", 3)), 3L));
    assertThrows(IllegalArgumentException.class, () -> parse(List.of(valid), 4L));
  }

  @Test
  void multiOptionCannotInferAllocationFromOnlyTotalQuantity() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ProductVariantStock.fromPayload(null, List.of("BLACK"), List.of("M", "L"), 7L));
    assertEquals(List.of(new ProductVariantStock("BLACK", "M", 3)), parse(null, 3L));
  }

  private static List<ProductVariantStock> parse(Object raw, Long total) {
    return ProductVariantStock.fromPayload(raw, List.of("BLACK"), List.of("M"), total);
  }
}

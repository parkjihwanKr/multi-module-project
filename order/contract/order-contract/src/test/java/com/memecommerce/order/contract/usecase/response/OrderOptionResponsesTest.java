package com.memecommerce.order.contract.usecase.response;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderOptionResponsesTest {
  @Test
  void getResponsesSerializeOptionListsRatherThanScalarEnums() throws Exception {
    var json = new ObjectMapper();
    var colors = List.of("BLACK", "WHITE");
    var sizes = List.of("M", "L");
    for (Object response :
        List.of(
            GetOrderResponse.builder().color(colors).size(sizes).build(),
            GetMyOrderResponse.builder().color(colors).size(sizes).build(),
            GetMyItemOrderResponse.builder().color(colors).size(sizes).build())) {
      var payload = json.readTree(json.writeValueAsString(response));
      assertEquals(json.valueToTree(colors), payload.path("color"));
      assertEquals(json.valueToTree(sizes), payload.path("size"));
      assertTrue(payload.path("items").isArray());
    }
  }

  @Test
  void legacyOrdersExposeEmptyLists() throws Exception {
    var json = new ObjectMapper();
    for (Object response :
        List.of(
            GetOrderResponse.builder().build(),
            GetMyOrderResponse.builder().build(),
            GetMyItemOrderResponse.builder().build())) {
      var payload = json.readTree(json.writeValueAsString(response));
      assertEquals(0, payload.path("color").size());
      assertTrue(payload.path("color").isArray());
      assertEquals(0, payload.path("size").size());
      assertTrue(payload.path("size").isArray());
    }
  }
}

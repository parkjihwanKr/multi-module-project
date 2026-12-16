package com.memecommerce.commerce.catalog.port.usecase.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CatalogOptionResponseTest {
  @Test void itemResponsePreservesOptionArraysAndTemporarySoldOutStatus() throws Exception {
    var response = GetCommerceCatalogItemResponse.builder().color(List.of("BLACK", "WHITE"))
        .size(List.of("M", "L")).tags(List.of("CUTE", "CALM"))
        .category("FASHION").status("TEMPORARILY_SOLD_OUT").build();
    var json = new ObjectMapper(); var payload = json.readTree(json.writeValueAsString(response));
    assertEquals(json.valueToTree(List.of("BLACK", "WHITE")), payload.path("color"));
    assertEquals(json.valueToTree(List.of("M", "L")), payload.path("size"));
    assertEquals("TEMPORARILY_SOLD_OUT", payload.path("status").asText());
    assertEquals(json.valueToTree(List.of("CUTE", "CALM")), payload.path("tags"));
    assertEquals("FASHION", payload.path("categories").asText());
    assertEquals(payload.path("category"), payload.path("categories"));
  }
}

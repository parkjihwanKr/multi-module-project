package com.memecommerce.product.infra.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ProductSearchJsonReader {

  public ProductSearchJsonReader() {
  }

  public static List<String> readStringList(JsonNode node) {
    if (node != null && node.isArray()) {
      List<String> values = new ArrayList<>();
      for (JsonNode item : node) {
        if (item != null && item.isTextual()) {
          values.add(item.asText());
        }
      }
      return values;
    }

    if (node != null && node.isTextual()) {
      return List.of(node.asText());
    }

    return List.of();
  }

  public static String readText(JsonNode node, String fieldName) {
    JsonNode value = node.path(fieldName);
    return value.isMissingNode() || value.isNull() ? null : value.asText();
  }

  public static BigDecimal readBigDecimal(JsonNode node, String fieldName) {
    JsonNode value = node.path(fieldName);
    if (value.isMissingNode() || value.isNull()) {
      return null;
    }
    if (value.isNumber()) {
      return value.decimalValue();
    }
    if (value.isTextual() && ProductSearchPageSupport.hasText(value.asText())) {
      return new BigDecimal(value.asText());
    }
    return null;
  }

  public static Long readLong(JsonNode node, String fieldName) {
    JsonNode value = node.path(fieldName);
    if (value.isMissingNode() || value.isNull()) {
      return null;
    }
    if (value.isNumber()) {
      return value.asLong();
    }
    if (value.isTextual() && ProductSearchPageSupport.hasText(value.asText())) {
      return Long.valueOf(value.asText());
    }
    return null;
  }

  public static Instant readInstant(JsonNode node, String fieldName) {
    JsonNode value = node.path(fieldName);
    if (value.isMissingNode() || value.isNull()) {
      return null;
    }
    if (value.isNumber()) {
      return Instant.ofEpochSecond(value.asLong());
    }
    if (value.isTextual() && ProductSearchPageSupport.hasText(value.asText())) {
      return Instant.parse(value.asText());
    }
    return null;
  }

  public ProductCustomException readFailed(String providerName) {
    return new ProductCustomException(
        ProductExceptionCode.PRODUCT_SEARCH_FAILED,
        providerName + " 상품 검색 응답을 읽는 중 오류가 발생했습니다.");
  }
}

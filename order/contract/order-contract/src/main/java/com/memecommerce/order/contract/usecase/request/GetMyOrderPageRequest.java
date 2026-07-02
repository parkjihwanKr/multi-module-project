package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.contract.support.OrderContractAssert;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMyOrderPageRequest {
  private final String sub;
  private final String status;
  private final List<String> orderTypeCodes;
  private final PageRequest pageRequest;

  @Builder
  private GetMyOrderPageRequest(String sub, String status, String type, PageRequest pageRequest) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);

    this.sub = sub;
    this.status = OrderContractAssert.normalizeCodeOrNull(status);
    this.orderTypeCodes = orderTypesOf(type);
    this.pageRequest = pageRequest;
  }

  public static GetMyOrderPageRequest of(String sub, String status, PageRequest pageRequest) {
    return new GetMyOrderPageRequest(sub, status, null, pageRequest);
  }

  public static GetMyOrderPageRequest of(
      String sub, String status, String type, PageRequest pageRequest) {
    return new GetMyOrderPageRequest(sub, status, type, pageRequest);
  }

  private static List<String> orderTypesOf(String rawType) {
    if (rawType == null || rawType.isBlank()) {
      return null;
    }

    return switch (rawType.trim().toUpperCase(Locale.ROOT).replace('-', '_')) {
      case "PRODUCT" -> List.of("PRODUCT");
      case "EMOJI" -> List.of("EMOJI");
      case "MEME_EMOJI" -> List.of("MEME_EMOJI");
      case "EMOJI_ITEM" -> List.of("EMOJI", "MEME_EMOJI");
      default -> splitTypes(rawType);
    };
  }

  private static List<String> splitTypes(String rawType) {
    String[] parts = rawType.split(",");
    List<String> result = new ArrayList<>();
    for (String part : parts) {
      String normalized = OrderContractAssert.normalizeCodeOrNull(part);
      if (normalized != null) {
        result.add(normalized);
      }
    }
    if (result.isEmpty()) {
      throw new IllegalArgumentException("type must not be blank");
    }
    return List.copyOf(result);
  }
}

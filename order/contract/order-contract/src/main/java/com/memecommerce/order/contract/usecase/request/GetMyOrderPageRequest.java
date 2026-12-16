package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.contract.support.OrderContractAssert;
import java.util.List;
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
    String normalizedType = OrderContractAssert.normalizeCodeOrNull(rawType);
    if (normalizedType == null || "ALL".equals(normalizedType)) {
      return null;
    }

    if ("EMOJI_ITEM".equals(normalizedType)) {
      return List.of("EMOJI", "MEME_EMOJI");
    }

    return List.of(normalizedType);
  }
}

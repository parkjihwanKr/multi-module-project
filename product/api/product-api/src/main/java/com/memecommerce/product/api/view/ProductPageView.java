package com.memecommerce.product.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Value;

public class ProductPageView {

  @Value
  @Builder
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static class PageView {
    Boolean hasMore;
    String nextCursor;
    List<ItemView> items;

    public static PageView from(boolean hasMore, String nextCursor, List<ItemView> items) {
      return PageView.builder()
          .hasMore(hasMore)
          .nextCursor(nextCursor)
          .items(items)
          .build();
    }
  }

  @Value
  @Builder
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static class ItemView {
    String id;
    String name;
    BigDecimal price;
    String status;
    String description;
    String createdAt;
    String userSub;
    String coverImageKey;
  }
}

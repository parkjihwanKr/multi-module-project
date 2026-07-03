package com.memecommerce.cart.port.export.usecase.query;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCartQuery {
  private final List<String> itemIdList;
  private final String sub;

  @Builder
  private GetCartQuery(List<String> itemIdList, String sub) {
    this.itemIdList = itemIdList;
    this.sub = sub;
  }

  public static GetCartQuery of(List<String> itemIdList, String sub) {
    return GetCartQuery.builder()
        .itemIdList(itemIdList)
        .sub(sub)
        .build();
  }
}

package com.memecommerce.common.pagination;

import java.util.Arrays;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PageResult<T> {
  List<T> items;
  String nextCursor;
  boolean hasMore;

  public static <T> PageResult<T> of(List<T> items, String nextCursor) {
    boolean hasMore = nextCursor != null;
    return PageResult.<T>builder()
        .items(items)
        .nextCursor(nextCursor)
        .hasMore(hasMore)
        .build();
  }

  public static <T> PageResult<T> empty() {
    return PageResult.<T>builder()
        .items(List.of())
        .nextCursor(null)
        .hasMore(false)
        .build();
  }
}

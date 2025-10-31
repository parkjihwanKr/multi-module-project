package com.memecommerce.common.pagination;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PageResult<T> {
  List<T> items;
  String nextCursor;
  boolean hasMore;
}

package com.memecommerce.common.pagination;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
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

  public static <T> PageResult<T> of(List<T> items, String nextCursor, boolean isHasMore) {
    return PageResult.<T>builder()
        .items(items)
        .nextCursor(nextCursor)
        .hasMore(isHasMore)
        .build();
  }

  public static <T> PageResult<T> empty() {
    return PageResult.<T>builder()
        .items(List.of())
        .nextCursor(null)
        .hasMore(false)
        .build();
  }

  public <R> PageResult<R> mapItems(Function<? super T, ? extends R> mapper) {
    Objects.requireNonNull(mapper, "mapper");
    if (items == null || items.isEmpty())
      return PageResult.of(List.of(), nextCursor, hasMore);

    List<R> mapped = new ArrayList<>(items.size());
    for (T item : items)
      mapped.add(mapper.apply(item));

    return PageResult.of(mapped, nextCursor, hasMore);
  }

  public <R> PageResult<R> flatMapItems(
      Function<? super List<T>, ? extends List<R>> mapper) {

    Objects.requireNonNull(mapper, "mapper");

    List<T> source = (items != null) ? items : List.of();
    List<R> mapped = mapper.apply(source);
    if (mapped == null) mapped = List.of();

    return PageResult.of(mapped, nextCursor, hasMore);
  }
}

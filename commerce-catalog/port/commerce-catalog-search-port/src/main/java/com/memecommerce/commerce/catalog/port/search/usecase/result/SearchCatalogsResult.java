package com.memecommerce.commerce.catalog.port.search.usecase.result;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SearchCatalogsResult {

  private final List<Item> items;
  private final long total;
  private final String nextToken;

  @Builder
  public SearchCatalogsResult(List<Item> items, long total, String nextToken) {
    this.items = items == null ? List.of() : List.copyOf(items);
    this.total = total;
    this.nextToken = nextToken;
  }

  @Getter
  public static class Item {

    private final String id;
    private final String title;
    private final String description;
    private final String category;
    private final List<String> tags;
    private final BigDecimal price;
    private final String coverImageKey;
    private final Long searchBoostScore;
    private final Instant createdAt;

    @Builder
    public Item(
        String id,
        String title,
        String description,
        String category,
        List<String> tags,
        BigDecimal price,
        String coverImageKey,
        Long searchBoostScore,
        Instant createdAt) {
      this.id = id;
      this.title = title;
      this.description = description;
      this.category = category;
      this.tags = tags == null ? List.of() : List.copyOf(tags);
      this.price = price;
      this.coverImageKey = coverImageKey;
      this.searchBoostScore = searchBoostScore;
      this.createdAt = createdAt;
    }

    public static Item of(
        String id,
        String title,
        String description,
        String category,
        List<String> tags,
        BigDecimal price,
        String coverImageKey,
        Long searchBoostScore,
        Instant createdAt) {
      return Item.builder()
          .id(id)
          .title(title)
          .description(description)
          .category(category)
          .tags(tags)
          .price(price)
          .coverImageKey(coverImageKey)
          .searchBoostScore(searchBoostScore)
          .createdAt(createdAt)
          .build();
    }
  }
}

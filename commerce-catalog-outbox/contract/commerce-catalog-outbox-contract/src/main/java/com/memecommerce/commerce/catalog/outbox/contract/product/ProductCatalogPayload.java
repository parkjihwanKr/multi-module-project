package com.memecommerce.commerce.catalog.outbox.contract.product;

import java.util.Collections;
import java.util.List;

public final class ProductCatalogPayload {
  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final List<String> color;
  private final List<String> size;
  private final String ownerSub;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String status;
  private final String createdAt;

  private ProductCatalogPayload(Builder builder) {
    this.id = requireText("id", builder.id);
    this.name = requireText("name", builder.name);
    this.description = normalizeBlankToNull(builder.description);
    this.price = requireText("price", builder.price);
    this.color = normalizeList(builder.color);
    this.size = normalizeList(builder.size);
    this.ownerSub = requireText("ownerSub", builder.ownerSub);
    this.ownerNickname = requireText("ownerNickname", builder.ownerNickname);
    this.coverImageKey = normalizeBlankToNull(builder.coverImageKey);
    this.tags = normalizeList(builder.tags);
    this.searchable = builder.searchable;
    this.searchBoostScore = normalizeSearchBoostScore(builder.searchBoostScore);
    this.status = requireText("status", builder.status);
    this.createdAt = requireText("createdAt", builder.createdAt);
  }

  public static ProductCatalogPayload of(
      String id,
      String name,
      String description,
      String price,
      List<String> color,
      List<String> size,
      String ownerSub,
      String ownerNickname,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String status,
      String createdAt
  ) {
    return builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .color(color)
        .size(size)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .status(status)
        .createdAt(createdAt)
        .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public String getPrice() {
    return price;
  }

  public List<String> getColor() {
    return color;
  }

  public List<String> getSize() {
    return size;
  }

  public String getOwnerSub() {
    return ownerSub;
  }

  public String getOwnerNickname() {
    return ownerNickname;
  }

  public String getCoverImageKey() {
    return coverImageKey;
  }

  public List<String> getTags() {
    return tags;
  }

  public boolean isSearchable() {
    return searchable;
  }

  public Long getSearchBoostScore() {
    return searchBoostScore;
  }

  public String getStatus() {
    return status;
  }

  public String getCreatedAt() {
    return createdAt;
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + "은(는) 필수입니다.");
    }

    return value;
  }

  private static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank()
        ? null
        : value;
  }

  private static List<String> normalizeList(List<String> values) {
    if (values == null || values.isEmpty()) {
      return Collections.emptyList();
    }

    return List.copyOf(values);
  }

  private static Long normalizeSearchBoostScore(Long searchBoostScore) {
    if (searchBoostScore == null) {
      return 0L;
    }

    if (searchBoostScore < 0L) {
      throw new IllegalArgumentException(
          "searchBoostScore는 0 이상이어야 합니다."
      );
    }

    return searchBoostScore;
  }

  public static final class Builder {

    private String id;
    private String name;
    private String description;
    private String price;
    private String category;
    private List<String> color;
    private List<String> size;
    private String ownerSub;
    private String ownerNickname;
    private String coverImageKey;
    private List<String> tags;
    private boolean searchable;
    private Long searchBoostScore;
    private String status;
    private String createdAt;

    private Builder() {
    }

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder description(String description) {
      this.description = description;
      return this;
    }

    public Builder price(String price) {
      this.price = price;
      return this;
    }

    public Builder category(String category) {
      this.category = category;
      return this;
    }

    public Builder color(List<String> color) {
      this.color = color == null ? List.of() : List.copyOf(color);
      return this;
    }

    public Builder size(List<String> size) {
      this.size = size == null ? List.of() : List.copyOf(size);
      return this;
    }

    public Builder ownerSub(String ownerSub) {
      this.ownerSub = ownerSub;
      return this;
    }

    public Builder ownerNickname(String ownerNickname) {
      this.ownerNickname = ownerNickname;
      return this;
    }

    public Builder coverImageKey(String coverImageKey) {
      this.coverImageKey = coverImageKey;
      return this;
    }

    public Builder tags(List<String> tags) {
      this.tags = tags;
      return this;
    }

    public Builder searchable(boolean searchable) {
      this.searchable = searchable;
      return this;
    }

    public Builder searchBoostScore(Long searchBoostScore) {
      this.searchBoostScore = searchBoostScore;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public Builder createdAt(String createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public ProductCatalogPayload build() {
      return new ProductCatalogPayload(this);
    }
  }
}

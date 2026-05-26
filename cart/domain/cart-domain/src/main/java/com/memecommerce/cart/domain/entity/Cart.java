package com.memecommerce.cart.domain.entity;

import com.memecommerce.cart.domain.CartItemType;
import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = Cart.Builder.class)
public final class Cart {
  public static final String USER_SUB_CREATED_AT_INDEX = "UserSubCreatedAtIndex";
  public static final String USER_SUB_ITEM_TYPE_INDEX = "UserSubItemTypeIndex";

  private final String id;
  private final String userSub;
  private final CartItemType itemType;
  private final String itemId;
  private final String title;
  private final String description;
  private final String thumbnailImageKey;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;
  private final boolean selected;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  public Cart(
      String id,
      String userSub,
      CartItemType itemType,
      String itemId,
      String title,
      String description,
      String thumbnailImageKey,
      long quantity,
      BigDecimal unitPrice,
      BigDecimal totalPrice,
      boolean selected,
      Instant createdAt,
      Instant updatedAt,
      Long ver) {
    this.id = id;
    this.userSub = userSub;
    this.itemType = itemType;
    this.itemId = itemId;
    this.title = title;
    this.description = description;
    this.thumbnailImageKey = thumbnailImageKey;
    this.quantity = quantity;
    this.unitPrice = unitPrice;
    this.totalPrice = totalPrice;
    this.selected = selected;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = {
      USER_SUB_CREATED_AT_INDEX,
      USER_SUB_ITEM_TYPE_INDEX
  })
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("itemType")
  @DynamoDbConvertedBy(CartItemTypeConverter.class)
  @DynamoDbSecondarySortKey(indexNames = USER_SUB_ITEM_TYPE_INDEX)
  public CartItemType getItemType() {
    return itemType;
  }

  @DynamoDbAttribute("itemId")
  public String getItemId() {
    return itemId;
  }

  @DynamoDbAttribute("title")
  public String getTitle() {
    return title;
  }

  @DynamoDbAttribute("description")
  public String getDescription() {
    return description;
  }

  @DynamoDbAttribute("thumbnailImageKey")
  public String getThumbnailImageKey() {
    return thumbnailImageKey;
  }

  @DynamoDbAttribute("quantity")
  public long getQuantity() {
    return quantity;
  }

  @DynamoDbAttribute("unitPrice")
  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  @DynamoDbAttribute("totalPrice")
  public BigDecimal getTotalPrice() {
    return totalPrice;
  }

  @DynamoDbAttribute("selected")
  public boolean isSelected() {
    return selected;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = USER_SUB_CREATED_AT_INDEX)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .userSub(userSub)
        .itemType(itemType)
        .itemId(itemId)
        .title(title)
        .description(description)
        .thumbnailImageKey(thumbnailImageKey)
        .quantity(quantity)
        .unitPrice(unitPrice)
        .totalPrice(totalPrice)
        .selected(selected)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private CartItemType itemType;
    private String itemId;
    private String title;
    private String description;
    private String thumbnailImageKey;
    private long quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private boolean selected;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder itemType(CartItemType v) { this.itemType = v; return this; }
    public Builder itemId(String v) { this.itemId = v; return this; }
    public Builder title(String v) { this.title = v; return this; }
    public Builder description(String v) { this.description = v; return this; }
    public Builder thumbnailImageKey(String v) { this.thumbnailImageKey = v; return this; }
    public Builder quantity(long v) { this.quantity = v; return this; }
    public Builder unitPrice(BigDecimal v) { this.unitPrice = v; return this; }
    public Builder totalPrice(BigDecimal v) { this.totalPrice = v; return this; }
    public Builder selected(boolean v) { this.selected = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Cart build() {
      return new Cart(
          id,
          userSub,
          itemType,
          itemId,
          title,
          description,
          thumbnailImageKey,
          quantity,
          unitPrice,
          totalPrice,
          selected,
          createdAt,
          updatedAt,
          ver);
    }
  }
}
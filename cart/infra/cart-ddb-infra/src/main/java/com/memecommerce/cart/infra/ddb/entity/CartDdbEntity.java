package com.memecommerce.cart.infra.ddb.entity;

import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.cart.infra.ddb.converter.CartItemTypeConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = CartDdbEntity.Builder.class)
public final class CartDdbEntity {

  public static final String USER_SUB_CREATED_AT_INDEX = "UserSubCreatedAtIndex";
  public static final String USER_SUB_ITEM_TYPE_INDEX = "UserSubItemTypeIndex";

  private final String id;
  private final String userSub;
  private final CartItemType itemType;
  private final String itemId;
  private final String title;
  private final String thumbnailImageKey;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;
  private final boolean selected;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private CartDdbEntity(Builder builder) {
    this.id = builder.id;
    this.userSub = builder.userSub;
    this.itemType = builder.itemType;
    this.itemId = builder.itemId;
    this.title = builder.title;
    this.thumbnailImageKey = builder.thumbnailImageKey;
    this.quantity = builder.quantity;
    this.unitPrice = builder.unitPrice;
    this.totalPrice = builder.totalPrice;
    this.selected = builder.selected;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
    this.ver = builder.ver;
  }

  public static Builder builder() {
    return new Builder();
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

  public static final class Builder {
    private String id;
    private String userSub;
    private CartItemType itemType;
    private String itemId;
    private String title;
    private String thumbnailImageKey;
    private long quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private boolean selected;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder userSub(String userSub) {
      this.userSub = userSub;
      return this;
    }

    public Builder itemType(CartItemType itemType) {
      this.itemType = itemType;
      return this;
    }

    public Builder itemId(String itemId) {
      this.itemId = itemId;
      return this;
    }

    public Builder title(String title) {
      this.title = title;
      return this;
    }

    public Builder thumbnailImageKey(String thumbnailImageKey) {
      this.thumbnailImageKey = thumbnailImageKey;
      return this;
    }

    public Builder quantity(long quantity) {
      this.quantity = quantity;
      return this;
    }

    public Builder unitPrice(BigDecimal unitPrice) {
      this.unitPrice = unitPrice;
      return this;
    }

    public Builder totalPrice(BigDecimal totalPrice) {
      this.totalPrice = totalPrice;
      return this;
    }

    public Builder selected(boolean selected) {
      this.selected = selected;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder ver(Long ver) {
      this.ver = ver;
      return this;
    }

    public CartDdbEntity build() {
      return new CartDdbEntity(this);
    }
  }
}
package com.memecommerce.cart.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = CartSummary.Builder.class)
public final class CartSummary {
  public static final String ID_PREFIX = "CART_SUMMARY#";

  private final String id;
  private final String userSub;
  private final int totalCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  public CartSummary(
      String id,
      String userSub,
      int totalCount,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.totalCount = totalCount;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static String idOf(String sub) {
    return ID_PREFIX + sub;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("userSub")
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("totalCount")
  public int getTotalCount() {
    return totalCount;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private int totalCount;
    private Instant createdAt;
    private Instant updatedAt;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder totalCount(int v) { this.totalCount = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public CartSummary build() {
      return new CartSummary(id, userSub, totalCount, createdAt, updatedAt);
    }
  }
}

package com.memecommerce.inventory.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

// Enhanced ddb table -> @DynamoDbVersionAttribute으로 버저닝 가능.
@DynamoDbImmutable(builder = Inventory.Builder.class)
public final class Inventory {

  private final String productId;        // 테이블 PK (HASH)

  private final Long availableQty;       // 현재 구매 가능한 수량
  private final Long reservedQty;        // HELD(예약)로 묶인 수량
  private final Long totalQty;           // (선택) 논리상 총 재고 = available + reserved (혹은 초기 총량)

  private final Instant createdAt;
  private final Instant updatedAt;

  private final Long ver;               // optimistic lock

  public Inventory(
      String productId, Long availableQty, Long reservedQty, Long totalQty,
      Instant createdAt, Instant updatedAt, Long ver) {
    this.productId = productId;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("productId")
  public String getProductId() {
    return productId;
  }

  @DynamoDbAttribute("availableQty")
  public Long getAvailableQty() {
    return availableQty;
  }

  @DynamoDbAttribute("reservedQty")
  public Long getReservedQty() {
    return reservedQty;
  }

  @DynamoDbAttribute("totalQty")
  public Long getTotalQty() {
    return totalQty;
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

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  public static final class Builder {

    private String productId;
    private Long availableQty;
    private Long reservedQty;
    private Long totalQty;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {
    }

    public Builder productId(String v) {
      this.productId = v;
      return this;
    }

    public Builder availableQty(Long v) {
      this.availableQty = v;
      return this;
    }

    public Builder reservedQty(Long v) {
      this.reservedQty = v;
      return this;
    }

    public Builder totalQty(Long v) {
      this.totalQty = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public static Builder builder() {
      return new Builder();
    }

    public Inventory build() {
      return new Inventory(
          productId,
          availableQty, reservedQty, totalQty,
          createdAt, updatedAt,
          ver
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }
}
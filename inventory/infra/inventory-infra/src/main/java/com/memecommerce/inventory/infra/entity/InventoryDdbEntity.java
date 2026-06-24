package com.memecommerce.inventory.infra.entity;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = InventoryDdbEntity.Builder.class)
public final class InventoryDdbEntity {

  private final String productId;
  private final Long availableQty;
  private final Long reservedQty;
  private final Long totalQty;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private InventoryDdbEntity(
      String productId,
      Long availableQty,
      Long reservedQty,
      Long totalQty,
      Instant createdAt,
      Instant updatedAt,
      Long ver
  ) {
    this.productId = productId;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  public static InventoryDdbEntity from(Inventory domain) {
    return builder()
        .productId(domain.getProductId())
        .availableQty(domain.getAvailableQty())
        .reservedQty(domain.getReservedQty())
        .totalQty(domain.getTotalQty())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .ver(domain.getVer())
        .build();
  }

  public Inventory toDomain() {
    return Inventory.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .build();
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

  public static Builder builder() {
    return new Builder();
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

    public Builder productId(String value) {
      this.productId = value;
      return this;
    }

    public Builder availableQty(Long value) {
      this.availableQty = value;
      return this;
    }

    public Builder reservedQty(Long value) {
      this.reservedQty = value;
      return this;
    }

    public Builder totalQty(Long value) {
      this.totalQty = value;
      return this;
    }

    public Builder createdAt(Instant value) {
      this.createdAt = value;
      return this;
    }

    public Builder updatedAt(Instant value) {
      this.updatedAt = value;
      return this;
    }

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public InventoryDdbEntity build() {
      return new InventoryDdbEntity(
          productId,
          availableQty,
          reservedQty,
          totalQty,
          createdAt,
          updatedAt,
          ver
      );
    }
  }
}
package com.memecommerce.reservation.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

/**
 * InventoryReservation 엔티티 (DynamoDB Enhanced Client - Immutable)
 * - 기본 테이블 키:
 *   - PK: reservationId (HASH)   // 보통 orderId를 그대로 사용 추천
 * - TTL:
 *   - ttl (N; epoch seconds)     // DynamoDB TTL 속성으로 지정
 * - GSI:
 *   1) ProductIdExpiresAtIndex
 *      - PK: productId
 *      - SK: expiresAt (N; epoch millis)
 *      - 용도: 특정 상품의 예약 현황 조회/디버깅/배치 해제 스캔에 도움
 *   2) StatusExpiresAtIndex
 *      - PK: status (HELD/CONFIRMED/RELEASED)
 *      - SK: expiresAt (N; epoch millis)
 *      - 용도: 만료된 HELD만 선별 처리(Streams 없이 배치 방식 사용 시)
 */
@DynamoDbImmutable(builder = InventoryReservation.Builder.class)
public final class InventoryReservation {
  private final String orderId;
  private final String productId;
  private final Long quantity;            // 예약 수량
  private final InventoryReservationStatus status; // HELD / CONSUMED / RELEASED / EXPIRED

  private final Instant createdAt;
  private final Instant expiresAt;
  private final Instant updatedAt;
  private final Instant releasedAt;

  private final Long ttl;                 // TTL epoch seconds (DynamoDB TTL attribute)
  private final Long ver;                 // optimistic lock

  private final String orderedSub;         // 누가 예약했는지
  private final String idempotencyKey;     // prepare 요청 멱등키와 연결

  public InventoryReservation(
      String orderId, String productId,
      Long quantity, InventoryReservationStatus status,
      Instant createdAt, Instant updatedAt, Instant expiresAt, Instant releasedAt,
      Long ttl, Long ver, String orderedSub, String idempotencyKey) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.expiresAt = expiresAt;
    this.releasedAt = releasedAt;
    this.ttl = ttl;
    this.ver = ver;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("orderId")
  public String getOrderId() { return orderId; }

  @DynamoDbAttribute("productId")
  @DynamoDbSecondaryPartitionKey(indexNames = { "ProductIdExpiresAtIndex" })
  public String getProductId() { return productId; }

  @DynamoDbAttribute("quantity")
  public Long getQuantity() { return quantity; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(InventoryReservationStatusConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = { "StatusExpiresAtIndex" })
  public InventoryReservationStatus getStatus() { return status; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("expiresAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = { "ProductIdExpiresAtIndex", "StatusExpiresAtIndex" })
  public Instant getExpiresAt() { return expiresAt; }

  @DynamoDbAttribute("releasedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getReleasedAt() { return releasedAt; }

  /**
   * DynamoDB TTL 속성 (epoch seconds).
   * 테이블 설정에서 TTL attribute name을 "ttl"로 지정.
   */
  @DynamoDbAttribute("ttl")
  public Long getTtl() { return ttl; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  @DynamoDbAttribute("orderedSub")
  public String getOrderedSub() { return orderedSub; }

  @DynamoDbAttribute("idempotencyKey")
  public String getIdempotencyKey() { return idempotencyKey; }

  public static final class Builder {
    private String orderId, productId, orderedSub, idempotencyKey;
    private Long quantity, ttl, ver;
    private InventoryReservationStatus status;
    private Instant createdAt, updatedAt, expiresAt, releasedAt;

    public Builder() {}

    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder quantity(Long v) { this.quantity = v; return this; }
    public Builder status(InventoryReservationStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder expiresAt(Instant v) { this.expiresAt = v; return this; }
    public Builder releasedAt(Instant v) { this.releasedAt = v; return this; }
    public Builder ttl(Long v) { this.ttl = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder orderedSub(String v) { this.orderedSub = v; return this; }
    public Builder idempotencyKey(String v) { this.idempotencyKey = v; return this; }

    public static Builder builder() { return new Builder(); }

    public InventoryReservation build() {
      return new InventoryReservation(
          orderId, productId, quantity,
          status, createdAt, updatedAt, expiresAt,
          releasedAt, ttl, ver, orderedSub, idempotencyKey);
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .expiresAt(expiresAt)
        .releasedAt(releasedAt)
        .ttl(ttl)
        .ver(ver)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey);
  }
}

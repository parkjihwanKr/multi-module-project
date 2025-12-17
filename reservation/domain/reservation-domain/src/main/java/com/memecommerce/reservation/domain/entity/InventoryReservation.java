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
 *
 * - 기본 테이블 키:
 *   - PK: reservationId (HASH)   // 보통 orderId를 그대로 사용 추천
 *
 * - TTL:
 *   - ttl (N; epoch seconds)     // DynamoDB TTL 속성으로 지정
 *
 * - (선택) GSI:
 *   1) ProductIdExpiresAtIndex
 *      - PK: productId
 *      - SK: expiresAt (N; epoch millis)
 *      - 용도: 특정 상품의 예약 현황 조회/디버깅/배치 해제 스캔에 도움
 *
 *   2) StatusExpiresAtIndex
 *      - PK: status (HELD/CONFIRMED/RELEASED)
 *      - SK: expiresAt (N; epoch millis)
 *      - 용도: 만료된 HELD만 선별 처리(Streams 없이 배치 방식 사용 시)
 */
@DynamoDbImmutable(builder = InventoryReservation.Builder.class)
public final class InventoryReservation {

  private final String reservationId;     // 테이블 PK
  private final String orderId;           // reservationId를 orderId로 쓰면 중복이지만, 디버깅/명확성 위해 둘 수도 있음
  private final String productId;

  private final Long quantity;            // 예약 수량
  private final InventoryReservationStatus status; // HELD / CONFIRMED / RELEASED

  private final Instant createdAt;
  private final Instant expiresAt;

  private final Long ttl;                 // TTL epoch seconds (DynamoDB TTL attribute)
  private final Long ver;                 // optimistic lock

  private final String orderedSub;         // 선택(누가 예약했는지)
  private final String idempotencyKey;     // 선택(prepare 요청 멱등키와 연결)

  public InventoryReservation(
      String reservationId, String orderId, String productId,
      Long quantity, InventoryReservationStatus status,
      Instant createdAt, Instant expiresAt, Long ttl,
      Long ver, String orderedSub, String idempotencyKey) {
    this.reservationId = reservationId;
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.status = status;
    this.createdAt = createdAt;
    this.expiresAt = expiresAt;
    this.ttl = ttl;
    this.ver = ver;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("reservationId")
  public String getReservationId() { return reservationId; }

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

  @DynamoDbAttribute("expiresAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = { "ProductIdExpiresAtIndex", "StatusExpiresAtIndex" })
  public Instant getExpiresAt() { return expiresAt; }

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

  // ---------- Builder (Product와 동일 스타일) ----------
  public static final class Builder {
    private String reservationId, orderId, productId, orderedSub, idempotencyKey;
    private Long quantity, ttl, ver;
    private InventoryReservationStatus status;
    private Instant createdAt, expiresAt;

    public Builder() {}

    public Builder reservationId(String v) { this.reservationId = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder quantity(Long v) { this.quantity = v; return this; }
    public Builder status(InventoryReservationStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder expiresAt(Instant v) { this.expiresAt = v; return this; }
    public Builder ttl(Long v) { this.ttl = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder orderedSub(String v) { this.orderedSub = v; return this; }
    public Builder idempotencyKey(String v) { this.idempotencyKey = v; return this; }

    public static Builder builder() { return new Builder(); }

    public InventoryReservation build() {
      return new InventoryReservation(
          reservationId, orderId, productId, quantity,
          status, createdAt, expiresAt, ttl,
          ver, orderedSub, idempotencyKey);
    }
  }
}

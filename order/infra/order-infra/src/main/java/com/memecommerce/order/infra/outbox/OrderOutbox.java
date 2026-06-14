package com.memecommerce.order.infra.outbox;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

/**
 * Order BC Outbox record
 * - Order ?곹깭 ?꾩씠? "?꾩냽 鍮꾨룞湲??묒뾽 ?덉빟"???먯옄?곸쑝濡??④린湲??꾪븳 ?덉퐫??
 * - ?ㅼ젣 泥섎━??DynamoDB Streams/Lambda(OutboxStreamHandler)媛 ?섑뻾
 */
@AllArgsConstructor
@DynamoDbImmutable(builder = OrderOutbox.Builder.class)
public final class OrderOutbox {

  /** Outbox PK (硫깅벑 ?? ?? ORDER_CANCELLED#{orderId} */
  private final String id;

  /** ?꾨찓???앸퀎??*/
  private final String orderId;
  private final String idempotencyKey;

  /** ?꾩냽 ?묒뾽 ???*/
  private final String productId;
  private final Long qty;

  /** ?대깽??二쇱껜 */
  private final String orderedSub;

  /** 泥섎━ ?곹깭: PENDING / PROCESSING / DONE / FAILED */
  private final OrderOutboxStatus status;

  /** ?대깽????? INVENTORY_RELEASE ??*/
  private final OrderOutboxType type;

  /** (?좏깮) payload JSON */
  private final String payload;

  /** ?쒓컙 */
  private final Instant createdAt;
  private final Instant updatedAt;

  /** (?좏깮) ?ㅽ뙣 ?뺣낫 */
  private final String lastError;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("orderId")
  public String getOrderId() { return orderId; }

  @DynamoDbAttribute("idempotencyKey")
  public String getIdempotencyKey() { return idempotencyKey; }

  @DynamoDbAttribute("productId")
  public String getProductId() { return productId; }

  @DynamoDbAttribute("qty")
  public Long getQty() { return qty; }

  @DynamoDbAttribute("orderedSub")
  public String getOrderedSub() { return orderedSub; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(OrderOutboxStatusConverter.class)
  public OrderOutboxStatus getStatus() { return status; }

  @DynamoDbAttribute("type")
  @DynamoDbConvertedBy(OrderOutboxTypeConverter.class)
  public OrderOutboxType getType() { return type; }

  @DynamoDbAttribute("payload")
  public String getPayload() { return payload; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("lastError")
  public String getLastError() { return lastError; }

  public static String cancelOutboxId(String orderId) {
    return "ORDER_CANCELLED#" + orderId;
  }

  public static final class Builder {
    private String id;
    private String orderId;
    private String idempotencyKey;
    private String productId;
    private Long qty;
    private String orderedSub;
    private OrderOutboxStatus status;
    private OrderOutboxType type;
    private String payload;
    private Instant createdAt;
    private Instant updatedAt;
    private String lastError;

    public Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder idempotencyKey(String v) { this.idempotencyKey = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder qty(Long v) { this.qty = v; return this; }
    public Builder orderedSub(String v) { this.orderedSub = v; return this; }
    public Builder status(OrderOutboxStatus v) { this.status = v; return this; }
    public Builder type(OrderOutboxType v) { this.type = v; return this; }
    public Builder payload(String v) { this.payload = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder lastError(String v) { this.lastError = v; return this; }

    public static Builder builder() { return new Builder(); }

    public OrderOutbox build() {
      return new OrderOutbox(
          id,
          orderId,
          idempotencyKey,
          productId,
          qty,
          orderedSub,
          status,
          type,
          payload,
          createdAt,
          updatedAt,
          lastError
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .qty(qty)
        .orderedSub(orderedSub)
        .status(status)
        .type(type)
        .payload(payload)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .lastError(lastError);
  }
}

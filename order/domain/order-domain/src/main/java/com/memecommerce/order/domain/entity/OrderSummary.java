package com.memecommerce.order.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = OrderSummary.Builder.class)
public final class OrderSummary {
  public static final String ID_PREFIX = "ORDER_SUMMARY#";

  private final String id;
  private final String userSub;
  private final int totalCount;
  private final int prepareCount;
  private final int paymentPendingCount;
  private final int paidCount;
  private final int shippingCount;
  private final int completedCount;
  private final int rejectedCount;
  private final int refundingCount;
  private final int cancelledCount;
  private final int refundedCount;
  private final int deletedCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  public OrderSummary(
      String id, String userSub, int totalCount, int prepareCount, int paymentPendingCount,
      int paidCount, int shippingCount, int completedCount, int rejectedCount,
      int refundingCount, int cancelledCount, int refundedCount, int deletedCount,
      Instant createdAt, Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.totalCount = totalCount;
    this.prepareCount = prepareCount;
    this.paymentPendingCount = paymentPendingCount;
    this.paidCount = paidCount;
    this.shippingCount = shippingCount;
    this.completedCount = completedCount;
    this.rejectedCount = rejectedCount;
    this.refundingCount = refundingCount;
    this.cancelledCount = cancelledCount;
    this.refundedCount = refundedCount;
    this.deletedCount = deletedCount;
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

  @DynamoDbAttribute("prepareCount")
  public int getPrepareCount() {
    return prepareCount;
  }

  @DynamoDbAttribute("paymentPendingCount")
  public int getPaymentPendingCount() {
    return paymentPendingCount;
  }

  @DynamoDbAttribute("paidCount")
  public int getPaidCount() {
    return paidCount;
  }

  @DynamoDbAttribute("shippingCount")
  public int getShippingCount() {
    return shippingCount;
  }

  @DynamoDbAttribute("completedCount")
  public int getCompletedCount() {
    return completedCount;
  }

  @DynamoDbAttribute("rejectedCount")
  public int getRejectedCount() {
    return rejectedCount;
  }

  @DynamoDbAttribute("refundingCount")
  public int getRefundingCount() {
    return refundingCount;
  }

  @DynamoDbAttribute("cancelledCount")
  public int getCancelledCount() {
    return cancelledCount;
  }

  @DynamoDbAttribute("refundedCount")
  public int getRefundedCount() {
    return refundedCount;
  }

  @DynamoDbAttribute("deletedCount")
  public int getDeletedCount() {
    return deletedCount;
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
    private int prepareCount;
    private int paymentPendingCount;
    private int paidCount;
    private int shippingCount;
    private int completedCount;
    private int rejectedCount;
    private int refundingCount;
    private int cancelledCount;
    private int refundedCount;
    private int deletedCount;
    private Instant createdAt;
    private Instant updatedAt;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder totalCount(int v) { this.totalCount = v; return this; }
    public Builder prepareCount(int v) { this.prepareCount = v; return this; }
    public Builder paymentPendingCount(int v) { this.paymentPendingCount = v; return this; }
    public Builder paidCount(int v) { this.paidCount = v; return this; }
    public Builder shippingCount(int v) { this.shippingCount = v; return this; }
    public Builder completedCount(int v) { this.completedCount = v; return this; }
    public Builder rejectedCount(int v) { this.rejectedCount = v; return this; }
    public Builder refundingCount(int v) { this.refundingCount = v; return this; }
    public Builder cancelledCount(int v) { this.cancelledCount = v; return this; }
    public Builder refundedCount(int v) { this.refundedCount = v; return this; }
    public Builder deletedCount(int v) { this.deletedCount = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public OrderSummary build() {
      return new OrderSummary(
          id, userSub, totalCount,
          prepareCount, paymentPendingCount, paidCount, shippingCount, completedCount,
          rejectedCount, refundingCount, cancelledCount, refundedCount, deletedCount,
          createdAt, updatedAt);
    }
  }
}

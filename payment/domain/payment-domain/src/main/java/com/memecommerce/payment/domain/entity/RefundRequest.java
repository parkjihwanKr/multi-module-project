package com.memecommerce.payment.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbBean
@Getter
@NoArgsConstructor
public class RefundRequest {

  private String orderId;
  private String refundId;

  private String reason;
  private Long cancelAmount;
  private Long taxFreeAmount;

  private String refundBank;
  private String refundAccountNumber;
  private String refundHolderName;

  private String idempotencyKey;

  private String status;

  private Long requestedAtEpochMillis;
  private Long processedAtEpochMillis;
  private Long updatedAtEpochMillis;

  private Long ttlEpochSeconds;

  @DynamoDbPartitionKey
  public String getOrderId() {
    return orderId;
  }

  public void setOrderId(String orderId) {
    this.orderId = orderId;
  }

  @DynamoDbSortKey
  public String getRefundId() {
    return refundId;
  }

  public void setRefundId(String refundId) {
    this.refundId = refundId;
  }

  public String getReason() {
    return reason;
  }

  public void setReason(String reason) {
    this.reason = reason;
  }

  public Long getCancelAmount() {
    return cancelAmount;
  }

  public void setCancelAmount(Long cancelAmount) {
    this.cancelAmount = cancelAmount;
  }

  public Long getTaxFreeAmount() {
    return taxFreeAmount;
  }

  public void setTaxFreeAmount(Long taxFreeAmount) {
    this.taxFreeAmount = taxFreeAmount;
  }

  public String getRefundBank() {
    return refundBank;
  }

  public void setRefundBank(String refundBank) {
    this.refundBank = refundBank;
  }

  public String getRefundAccountNumber() {
    return refundAccountNumber;
  }

  public void setRefundAccountNumber(String refundAccountNumber) {
    this.refundAccountNumber = refundAccountNumber;
  }

  public String getRefundHolderName() {
    return refundHolderName;
  }

  public void setRefundHolderName(String refundHolderName) {
    this.refundHolderName = refundHolderName;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public void setIdempotencyKey(String idempotencyKey) {
    this.idempotencyKey = idempotencyKey;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getRequestedAtEpochMillis() {
    return requestedAtEpochMillis;
  }

  public void setRequestedAtEpochMillis(Long requestedAtEpochMillis) {
    this.requestedAtEpochMillis = requestedAtEpochMillis;
  }

  public Long getProcessedAtEpochMillis() {
    return processedAtEpochMillis;
  }

  public void setProcessedAtEpochMillis(Long processedAtEpochMillis) {
    this.processedAtEpochMillis = processedAtEpochMillis;
  }

  public Long getUpdatedAtEpochMillis() {
    return updatedAtEpochMillis;
  }

  public void setUpdatedAtEpochMillis(Long updatedAtEpochMillis) {
    this.updatedAtEpochMillis = updatedAtEpochMillis;
  }

  public Long getTtlEpochSeconds() {
    return ttlEpochSeconds;
  }

  public void setTtlEpochSeconds(Long ttlEpochSeconds) {
    this.ttlEpochSeconds = ttlEpochSeconds;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = "gsi1")
  public String getGsi1pk() {
    return refundId;
  }

  public void setGsi1pk(String ignored) {
  }

  @DynamoDbSecondarySortKey(indexNames = "gsi1")
  public Long getGsi1sk() {
    return requestedAtEpochMillis == null ? 0L : requestedAtEpochMillis;
  }

  public void setGsi1sk(Long ignored) {
  }

  public static RefundRequest of(
      String orderId,
      String refundId,
      String reason,
      Long cancelAmount,
      Long taxFreeAmount,
      RefundReceiveAccount refundReceiveAccount,
      String idempotencyKey,
      String status,
      Long requestedAtEpochMillis,
      Long ttlEpochSeconds
  ) {
    RefundRequest r = new RefundRequest();
    r.setOrderId(orderId);
    r.setRefundId(refundId);
    r.setReason(reason);
    r.setCancelAmount(cancelAmount);
    r.setTaxFreeAmount(taxFreeAmount);

    if (refundReceiveAccount != null) {
      r.setRefundBank(refundReceiveAccount.getBank());
      r.setRefundAccountNumber(refundReceiveAccount.getAccountNumber());
      r.setRefundHolderName(refundReceiveAccount.getHolderName());
    }

    r.setIdempotencyKey(idempotencyKey);
    r.setStatus(status);

    r.setRequestedAtEpochMillis(requestedAtEpochMillis);
    r.setUpdatedAtEpochMillis(requestedAtEpochMillis);

    r.setTtlEpochSeconds(ttlEpochSeconds);
    return r;
  }

  public RefundReceiveAccount refundReceiveAccountOrNull() {
    if (refundAccountNumber == null || refundAccountNumber.isBlank()) return null;
    return RefundReceiveAccount.of(refundBank, refundAccountNumber, refundHolderName);
  }

  @Getter
  public static class RefundReceiveAccount {
    private final String bank;
    private final String accountNumber;
    private final String holderName;

    private RefundReceiveAccount(String bank, String accountNumber, String holderName) {
      this.bank = bank;
      this.accountNumber = accountNumber;
      this.holderName = holderName;
    }

    public static RefundReceiveAccount of(String bank, String accountNumber, String holderName) {
      return new RefundReceiveAccount(bank, accountNumber, holderName);
    }
  }
}

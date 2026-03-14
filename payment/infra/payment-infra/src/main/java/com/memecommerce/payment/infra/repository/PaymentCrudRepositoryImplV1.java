package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.repository.PaymentCrudRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

public class PaymentCrudRepositoryImplV1 implements PaymentCrudRepositoryV1 {
  private final DynamoDbTable<Payment> table;

  // GSI: paymentKeyIdIndex (GSI PK = paymentKeyId)
  private static final String PAYMENT_KEY_ID_INDEX = "paymentKeyIdIndex";

  public PaymentCrudRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String paymentTable) {
    if (enhanced == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);
    if (paymentTable == null || paymentTable.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE);

    this.table = enhanced.table(
        paymentTable, TableSchema.fromImmutableClass(Payment.class));
  }

  @Override
  public void save(Payment payment) {
    if (payment == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "payment");
    table.putItem(payment);
  }

  @Override
  public Optional<Payment> findById(String orderId) {
    if (orderId == null || orderId.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "orderId");
    return existingPendingByOrderId(orderId);
  }

  @Override
  public Optional<Payment> findByPaymentKeyId(String paymentKeyId) {
    if (paymentKeyId == null || paymentKeyId.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "paymentKeyId");
    return existingPendingByPaymentKeyId(paymentKeyId);
  }

  @Override
  public Optional<Payment> getVerById(String orderId) {
    if (orderId == null || orderId.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "orderId");
    return Optional.ofNullable(table.getItem(keyOf(orderId)));
  }

  private Optional<Payment> findFirstPendingFromPages(SdkIterable<Page<Payment>> pages) {
    for (Page<Payment> page : pages) {
      for (Payment payment : page.items()) {
        if (PaymentStatus.PENDING.equals(payment.getStatus()))
          return Optional.of(payment);
      }
    }
    return Optional.empty();
  }

  private Optional<Payment> existingPendingByOrderId(String orderId) {
    // Base table query (PK = orderId)
    SdkIterable<Page<Payment>> pages = table.query(q -> q
        .queryConditional(QueryConditional.keyEqualTo(keyOf(orderId))));
    return findFirstPendingFromPages(pages);
  }

  private Optional<Payment> existingPendingByPaymentKeyId(String paymentKeyId) {
    // GSI query (GSI PK = paymentKeyId)
    DynamoDbIndex<Payment> index = table.index(PAYMENT_KEY_ID_INDEX);
    SdkIterable<Page<Payment>> pages = index.query(q -> q
        .queryConditional(QueryConditional.keyEqualTo(keyOf(paymentKeyId))));
    return findFirstPendingFromPages(pages);
  }

  private static Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}

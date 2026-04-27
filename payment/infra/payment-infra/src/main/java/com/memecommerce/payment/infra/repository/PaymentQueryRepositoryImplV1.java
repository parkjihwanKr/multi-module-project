package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class PaymentQueryRepositoryImplV1 implements PaymentQueryRepositoryV1 {
  private final DynamoDbTable<Payment> table;

  public PaymentQueryRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String paymentTable) {
    if (enhanced == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);
    if (paymentTable == null || paymentTable.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE);

    this.table = enhanced.table(
        paymentTable, TableSchema.fromImmutableClass(Payment.class));
  }

  @Override
  public Optional<Payment> getPaymentWithVerById(String orderId) {
    if (orderId == null || orderId.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "orderId");
    return Optional.ofNullable(table.getItem(keyOf(orderId)));
  }

  @Override
  public Optional<Payment> getByIdentityId(String orderId, String paymentIntentKey) {
    if (orderId == null || orderId.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "orderId");
    if (paymentIntentKey == null || paymentIntentKey.isBlank())
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS, "paymentIntentKey");
    return Optional.ofNullable(table.getItem(keyOf(orderId)));
  }

  private static Key keyOf(String partitionKey) {
    return Key.builder().partitionValue(partitionKey).build();
  }
}

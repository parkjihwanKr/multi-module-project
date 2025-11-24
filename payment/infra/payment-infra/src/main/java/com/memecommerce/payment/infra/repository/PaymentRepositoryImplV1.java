package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.repository.PaymentRepositoryV1;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class PaymentRepositoryImplV1 implements PaymentRepositoryV1 {
  private final DynamoDbTable<Payment> table;

  public PaymentRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(Payment.class));
  }

  @Override
  public void save(Payment payment) {
    assertKeys(payment.getId());
    // 조건부 Put — id 중복 방지
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#id)")
        .putExpressionName("#id", "id")
        .build();
    // 위쪽에 ConditionCheckFailException 처리 존재
    table.putItem(r -> r.item(payment).conditionExpression(notExists));
  }

  private static void assertKeys(String pk) {
    if (pk == null || pk.isBlank())
      throw new IllegalArgumentException("order pk is required");
  }
}

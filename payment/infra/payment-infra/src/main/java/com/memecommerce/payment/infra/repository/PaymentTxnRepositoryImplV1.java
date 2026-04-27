package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV1;
import com.memecommerce.payment.port.usecase.result.ConfirmTxnResult;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Deprecated
public class PaymentTxnRepositoryImplV1 implements PaymentTxnRepositoryV1 {

  private final DynamoDbClient ddb;
  private final String paymentTable;
  private final String outboxTable;

  public PaymentTxnRepositoryImplV1(
      DynamoDbClient ddb, String paymentTable, String outboxTable) {
    this.ddb = ddb;
    this.paymentTable = paymentTable;
    this.outboxTable = outboxTable;
  }

  @Override
  public ConfirmTxnResult applyConfirmedPayment() {
    return ConfirmTxnResult.of(
        null, null, null,
        null, null, null);
  }
}

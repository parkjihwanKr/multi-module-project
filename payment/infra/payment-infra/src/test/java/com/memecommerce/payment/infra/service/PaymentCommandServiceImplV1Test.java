package com.memecommerce.payment.infra.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.constants.PaymentDdbTokens;
import com.memecommerce.payment.infra.repository.PaymentAtomicDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentTxnDdbAdapterV2;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

class PaymentCommandServiceImplV1Test {

  @Test
  void asyncConfirmationPersistsTheInjectedClockTime() {
    Instant now = Instant.parse("2026-10-15T00:00:00Z");
    DynamoDbClient client = mock(DynamoDbClient.class);
    PaymentCommandServiceImplV1 service =
        new PaymentCommandServiceImplV1(
            Clock.fixed(now, ZoneOffset.UTC),
            new PaymentFactory(),
            mock(PaymentAtomicDdbAdapterV1.class),
            new PaymentTxnDdbAdapterV2(client, "payments", "payment-outbox"));

    service.confirmAsync("payment-1", "outbox-1");

    ArgumentCaptor<TransactWriteItemsRequest> transaction =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(client).transactWriteItems(transaction.capture());
    assertEquals(
        Long.toString(now.toEpochMilli()),
        transaction
            .getValue()
            .transactItems()
            .get(0)
            .update()
            .expressionAttributeValues()
            .get(PaymentDdbTokens.VALUE_NOW)
            .n());
  }
}

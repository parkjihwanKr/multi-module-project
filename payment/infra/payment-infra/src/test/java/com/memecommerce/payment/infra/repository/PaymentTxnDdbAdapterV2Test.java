package com.memecommerce.payment.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.mapper.PaymentRecordMapper;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class PaymentTxnDdbAdapterV2Test {
  @ParameterizedTest
  @EnumSource(
      value = PaymentItemTargetType.class,
      names = {"EMOJI", "MEME_EMOJI"})
  void createsPaymentAndConfirmedOutboxInOneTransaction(PaymentItemTargetType targetType) {
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    DynamoDbClient client =
        (DynamoDbClient)
            Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {DynamoDbClient.class},
                (proxy, method, args) -> {
                  if ("transactWriteItems".equals(method.getName())) {
                    captured.set((TransactWriteItemsRequest) args[0]);
                    return TransactWriteItemsResponse.builder().build();
                  }
                  if ("serviceName".equals(method.getName())) return "DynamoDb";
                  throw new UnsupportedOperationException(method.getName());
                });

    var payment =
        new PaymentFactory()
            .target(
                targetType,
                "order-1",
                "item-1",
                "user-1",
                "idem-1",
                1L,
                "TOSS",
                BigDecimal.valueOf(1000),
                "KRW",
                "key-1",
                "DONE",
                "CARD",
                "2026-08-19T00:00:00Z",
                null,
                Instant.parse("2026-08-19T00:00:00Z"));

    new PaymentTxnDdbAdapterV2(client, "payments", "payment-outbox").createTarget(payment);

    assertEquals(2, captured.get().transactItems().size());
    assertEquals("KRW", captured.get().transactItems().get(1).put().item().get("currency").s());
    assertEquals("payments", captured.get().transactItems().get(0).put().tableName());
    assertEquals("payment-outbox", captured.get().transactItems().get(1).put().tableName());
    assertEquals(
        targetType.getCode(),
        captured.get().transactItems().get(1).put().item().get("targetType").s());
    assertEquals(
        "user-1", captured.get().transactItems().get(1).put().item().get("orderedSub").s());
    assertEquals("1000", captured.get().transactItems().get(1).put().item().get("amount").s());
    assertEquals(
        Long.toString(payment.getCreatedAt().toEpochMilli()),
        captured.get().transactItems().get(1).put().item().get("createdAt").n());
  }

  @org.junit.jupiter.api.Test
  void refund_updatesPaymentAndCreatesOrderRefundCompletedOutboxInOneTransaction() {
    AtomicReference<TransactWriteItemsRequest> captured = new AtomicReference<>();
    var payment =
        com.memecommerce.payment.domain.entity.Payment.builder()
            .id("ORDER#order-1")
            .itemTargetType(PaymentItemTargetType.PRODUCT)
            .targetId("order-1")
            .targetItemId("product-1")
            .sub("user-1")
            .status(PaymentStatus.REFUNDING)
            .refundStatus(RefundStatus.REFUNDING)
            .paymentIntentId("REFUNDING#refund-1")
            .provider(PaymentProvider.TOSS)
            .paymentKeyId("payment-key-1")
            .amount(BigDecimal.valueOf(10_000))
            .currency("KRW")
            .ver(1L)
            .createdAt(Instant.parse("2026-09-01T00:00:00Z"))
            .updatedAt(Instant.parse("2026-09-01T00:00:00Z"))
            .build();
    Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item =
        PaymentRecordMapper.toItem(payment);
    DynamoDbClient client =
        (DynamoDbClient)
            Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {DynamoDbClient.class},
                (proxy, method, args) -> {
                  if ("transactWriteItems".equals(method.getName())) {
                    captured.set((TransactWriteItemsRequest) args[0]);
                    return TransactWriteItemsResponse.builder().build();
                  }
                  if ("getItem".equals(method.getName()))
                    return GetItemResponse.builder().item(item).build();
                  if ("serviceName".equals(method.getName())) return "DynamoDb";
                  throw new UnsupportedOperationException(method.getName());
                });

    new PaymentTxnDdbAdapterV2(client, "payments", "payment-outbox")
        .refund(
            RefundPaymentTxnCommand.builder()
                .orderId("order-1")
                .provider("TOSS")
                .providerPaymentKey("payment-key-1")
                .idempotencyKey("REFUNDING#refund-1")
                .cancelAmount(10_000L)
                .cancelStatus("DONE")
                .canceledAt(OffsetDateTime.parse("2026-09-02T00:00:00Z"))
                .cancelReason("판매자 취소")
                .now(Instant.parse("2026-09-02T00:00:00Z"))
                .expectedVer(1L)
                .build());

    assertEquals(2, captured.get().transactItems().size());
    assertEquals("KRW", captured.get().transactItems().get(1).put().item().get("currency").s());
    assertEquals("payments", captured.get().transactItems().get(0).update().tableName());
    assertEquals("payment-outbox", captured.get().transactItems().get(1).put().tableName());
    assertEquals(
        "ORDER_REFUND_COMPLETED",
        captured.get().transactItems().get(1).put().item().get("eventType").s());
    assertEquals("order-1", captured.get().transactItems().get(1).put().item().get("orderId").s());
    assertEquals("10000", captured.get().transactItems().get(1).put().item().get("amount").s());
    assertEquals(
        Long.toString(Instant.parse("2026-09-02T00:00:00Z").toEpochMilli()),
        captured.get().transactItems().get(1).put().item().get("createdAt").n());
  }
}

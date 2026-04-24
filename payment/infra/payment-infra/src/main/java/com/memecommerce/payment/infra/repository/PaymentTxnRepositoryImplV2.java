package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentConstants;
import com.memecommerce.payment.infra.constants.PaymentOutboxConstants;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class PaymentTxnRepositoryImplV2 implements PaymentTxnRepositoryV2 {

  private final DynamoDbClient dynamoDbClient;
  private final String paymentTable;
  private final String outboxTable;

  public PaymentTxnRepositoryImplV2(
      DynamoDbClient dynamoDbClient, String paymentTable, String outboxTable){
    if (dynamoDbClient == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);

    if (paymentTable == null || paymentTable.isBlank())
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_TABLE, " (paymentTable)");

    if (outboxTable == null || outboxTable.isBlank())
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_TABLE, " (outboxTable)");

    this.dynamoDbClient = dynamoDbClient;
    this.paymentTable = paymentTable;
    this.outboxTable = outboxTable;
  }

  @Override
  public void confirmSync(Payment payment) {
    if (payment == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT);

    if (isBlank(payment.getId()))
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          "payment.id"
      );

    // 1) Payment 저장
    // - 최초 생성: attribute_not_exists(id)
    // - 재시도: status == PENDING AND paymentKeyId 동일일 때만 허용
    Put putPayment = Put.builder()
        .tableName(paymentTable)
        .item(toPaymentItem(payment))
        .conditionExpression(
            "attribute_not_exists(#id) OR (#status = :pending AND #paymentKeyId = :pk)"
        )
        .expressionAttributeNames(Map.of(
            "#id", PaymentConstants.ID,
            "#status", PaymentConstants.STATUS,
            "#paymentKeyId", PaymentConstants.PAYMENT_KEY_ID
        ))
        .expressionAttributeValues(Map.of(
            ":pending", s(PaymentStatus.PENDING.name()),
            ":pk", s(payment.getPaymentKeyId())
        ))
        .build();

    // 2) Payment outbox
    // - id = PAYMENT_CONFIRMED#orderId#paymentId (PaymentOutbox 내부 규칙)
    // - 여기서는 orderId == payment.getId() (pk 정책)로 간주
    PaymentOutbox outbox = PaymentOutbox.newPaymentConfirmed(payment.getId());

    Put putOutbox = Put.builder()
        .tableName(outboxTable)
        .item(toOutboxItem(outbox))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", PaymentOutboxConstants.ID))
        .build();

    // 3) TransWrite
    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().put(putPayment).build(),
            TransactWriteItem.builder().put(putOutbox).build()
        )
        .build();

    dynamoDbClient.transactWriteItems(req);
  }

  @Override
  public void confirmAsync(String orderId, String outboxId) {
    if (isBlank(orderId))
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "orderId");
    if (isBlank(outboxId))
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "outboxId");

    Instant now = Instant.now();

    // 1) Payment: PENDING -> SUCCEEDED (id == orderId 정책)
    Update updatePayment = Update.builder()
        .tableName(paymentTable)
        .key(pk(orderId))
        .updateExpression("SET #status = :next, #updatedAt = :now")
        .conditionExpression("attribute_exists(#id) AND #status = :pending")
        .expressionAttributeNames(Map.of(
            "#id", PaymentConstants.ID,
            "#status", PaymentConstants.STATUS,
            "#updatedAt", PaymentConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":next", s(PaymentStatus.SUCCEEDED.name()),
            ":pending", s(PaymentStatus.PENDING.name()),
            ":now", n(now.toEpochMilli())
        ))
        .build();

    // 2) Outbox: PENDING -> DONE (id == outboxId)
    Update updateOutbox = Update.builder()
        .tableName(outboxTable)
        .key(pkOutbox(outboxId))
        .updateExpression("SET #status = :done, #updatedAt = :now")
        .conditionExpression("attribute_exists(#id) AND #status = :pending")
        .expressionAttributeNames(Map.of(
            "#id", PaymentOutboxConstants.ID,
            "#status", PaymentOutboxConstants.STATUS,
            "#updatedAt", PaymentOutboxConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":done", s(PaymentOutboxStatus.DONE.getCode()),
            ":pending", s(PaymentOutboxStatus.PENDING.getCode()),
            ":now", n(now.toEpochMilli())
        ))
        .build();

    // 3) TransactWrite
    try {
      TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updatePayment).build(),
              TransactWriteItem.builder().update(updateOutbox).build()
          )
          .build();

      dynamoDbClient.transactWriteItems(req);

    } catch (ConditionalCheckFailedException | TransactionCanceledException ex) {
      // 이미 처리됐거나(멱등), 상태가 예상과 다름
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  @Override
  public Payment refund(RefundPaymentTxnCommand cmd) {
    if (isBlank(cmd.getOrderId()))
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "orderId");

    // 1) 환불
    Map<String, String> keys = getRefundAttributeKeys();
    Map<String, AttributeValue> values = refundAttributeValues(cmd);

    Update updatePayment = Update.builder()
        .tableName(paymentTable)
        .key(pk(cmd.getOrderId()))
        .updateExpression(
            "SET #status = :refunded, " +
                "    #updatedAt = :now, " +
                "    #providerStatus = :cancelStatus, " +
                "    #refundCompletedAt = :refundCompletedAt, " +
                "    #refundReason = :refundReason, " +
                "    #refundStatus = :refundSucceeded " +
                "ADD #ver :inc"
        )
        .conditionExpression(
            "attribute_exists(#id) " +
                "AND #status = :refunding " +
                "AND #amount = :cancelAmount " +
                "AND #paymentIntentId = :idempotencyKey " +
                "AND #refundStatus = :expectedRefundStatus " +
                "AND #ver = :expectedVer " +
                "AND attribute_not_exists(#refundCompletedAt)"
        )
        .expressionAttributeNames(keys)
        .expressionAttributeValues(values)
        .build();

    // 2) TransactWrite
    try {
      TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updatePayment).build()
          )
          .build();

      dynamoDbClient.transactWriteItems(req);

      // 4) 반환용 최신 Order 조회 (TransactWrite는 ALL_NEW 반환 불가)
      Map<String, AttributeValue> items = dynamoDbClient.getItem(g -> g
              .tableName(paymentTable)
              .key(Map.of(PaymentConstants.ID, s(cmd.getOrderId()))))
          .item();
      return mapToPayment(items);
    } catch (ConditionalCheckFailedException | TransactionCanceledException ex) {
      // 이미 처리됐거나(멱등), 상태가 예상과 다름
      Payment current = findRefundedPayment(cmd);
      if (current != null) {
        return current;
      }
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  private Payment findRefundedPayment(RefundPaymentTxnCommand cmd) {
    Map<String, AttributeValue> items = dynamoDbClient.getItem(g -> g
            .tableName(paymentTable)
            .key(Map.of(PaymentConstants.ID, s(cmd.getOrderId()))))
        .item();
    if (items == null || items.isEmpty()) {
      return null;
    }
    String status = readS(items, PaymentConstants.STATUS);
    String refundStatus = readS(items, PaymentConstants.REFUND_STATUS);
    String idempotencyKey = readS(items, PaymentConstants.PAYMENT_INTENT_ID);
    boolean sameIdempotencyKey =
        cmd.getIdempotencyKey() != null && cmd.getIdempotencyKey().equals(idempotencyKey);
    boolean refunded =
        PaymentStatus.REFUNDED.name().equals(status)
            && RefundStatus.SUCCEEDED.name().equals(refundStatus);
    return sameIdempotencyKey && refunded ? mapToPayment(items) : null;
  }

  private static Map<String, AttributeValue> toPaymentItem(Payment p) {
    Map<String, AttributeValue> m = new HashMap<>();

    // PK
    m.put(PaymentConstants.ID, s(p.getId())); // policy: id == orderId

    // status / timestamps / ver (버전은 Enhanced 전용이므로 low-level put에서는 직접 세팅 안 하는 편이 안전)
    if (p.getStatus() != null) m.put(PaymentConstants.STATUS, s(p.getStatus().name()));
    putInstantAsEpochMillis(m, PaymentConstants.CREATED_AT, p.getCreatedAt());
    putInstantAsEpochMillis(m, PaymentConstants.UPDATED_AT, p.getUpdatedAt());

    // product
    if (!isBlank(p.getProductId()))
      m.put(PaymentConstants.PRODUCT_ID, s(p.getProductId()));
    if (p.getproductQty() != null)
      m.put(PaymentConstants.PRODUCT_QTY, n(p.getproductQty()));

    // ledger
    if (p.getAmount() != null)
      m.put(PaymentConstants.AMOUNT, n(p.getAmount().toPlainString()));
    if (!isBlank(p.getCurrency()))
      m.put(PaymentConstants.CURRENCY, s(p.getCurrency()));

    // pg
    PaymentProvider provider = p.getProvider();
    if (provider != null) m.put(PaymentConstants.PROVIDER, s(provider.name()));
    if (!isBlank(p.getPaymentMethod()))
      m.put(PaymentConstants.PAYMENT_METHOD, s(p.getPaymentMethod()));
    if (!isBlank(p.getPaymentIntentId()))
      m.put(PaymentConstants.PAYMENT_INTENT_ID, s(p.getPaymentIntentId()));
    if (!isBlank(p.getReceiptUrl()))
      m.put(PaymentConstants.RECEIPT_URL, s(p.getReceiptUrl()));
    if (!isBlank(p.getPaymentKeyId()))
      m.put(PaymentConstants.PAYMENT_KEY_ID, s(p.getPaymentKeyId()));
    if (!isBlank(p.getProviderStatus()))
      m.put(PaymentConstants.PROVIDER_STATUS, s(p.getProviderStatus()));
    putInstantAsEpochMillis(m, PaymentConstants.APPROVED_AT, p.getApprovedAt());

    // refund fields (있으면 저장)
    if (p.getRefundStatus() != null) m.put(PaymentConstants.REFUND_STATUS, s(p.getRefundStatus().name()));
    putInstantAsEpochMillis(m, PaymentConstants.REFUND_REQUESTED_AT, p.getRefundRequestedAt());
    putInstantAsEpochMillis(m, PaymentConstants.REFUND_PROCESSED_AT, p.getRefundProcessedAt());
    putInstantAsEpochMillis(m, PaymentConstants.REFUND_COMPLETED_AT, p.getRefundCompletedAt());
    if (!isBlank(p.getRefundReason())) m.put(PaymentConstants.REFUND_REASON, s(p.getRefundReason()));

    return m;
  }

  private static Map<String, AttributeValue> toOutboxItem(PaymentOutbox o) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put(PaymentOutboxConstants.ID, s(o.getId()));
    m.put(PaymentOutboxConstants.EVENT_TYPE,
        s(enumName(o.getEventType(), PaymentOutboxEventType.PAYMENT_CONFIRMED.name())));
    m.put(PaymentOutboxConstants.STATUS,
        s(enumName(o.getStatus(), PaymentOutboxStatus.PENDING.name())));
    putInstantAsEpochMillis(m, PaymentOutboxConstants.CREATED_AT, o.getCreatedAt());
    putInstantAsEpochMillis(m, PaymentOutboxConstants.UPDATED_AT, o.getUpdatedAt());
    m.put(PaymentOutboxConstants.ORDER_ID, s(o.getOrderId()));
    return m;
  }

  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }

  private static AttributeValue n(Long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }

  private static AttributeValue n(String v) {
    return AttributeValue.builder().n(v).build();
  }

  private static void putInstantAsEpochMillis(
      Map<String, AttributeValue> m, String key, Instant t) {
    if (t == null) return;
    m.put(key, AttributeValue.builder().n(Long.toString(t.toEpochMilli())).build());
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }

  private static String enumName(Enum<?> e, String fallback) {
    return e == null ? fallback : e.name();
  }

  private Map<String, AttributeValue> pk(String paymentId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentConstants.ID, s(paymentId));
    return key;
  }

  private Map<String, AttributeValue> pkOutbox(String outboxId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentOutboxConstants.ID, s(outboxId));
    return key;
  }

  private Map<String, String> getRefundAttributeKeys() {
    Map<String, String> keys = new HashMap<>();

    keys.put("#id", PaymentConstants.ID);
    keys.put("#status", PaymentConstants.STATUS);
    keys.put("#updatedAt", PaymentConstants.UPDATED_AT);
    keys.put("#providerStatus", PaymentConstants.PROVIDER_STATUS);
    keys.put("#amount", PaymentConstants.AMOUNT);
    keys.put("#paymentIntentId", PaymentConstants.PAYMENT_INTENT_ID);
    keys.put("#refundStatus", PaymentConstants.REFUND_STATUS);
    keys.put("#refundCompletedAt", PaymentConstants.REFUND_COMPLETED_AT);
    keys.put("#refundReason", PaymentConstants.REFUND_REASON);
    keys.put("#ver", PaymentConstants.VER);

    return keys;
  }

  private Map<String, AttributeValue> refundAttributeValues(RefundPaymentTxnCommand cmd){
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":refunded", s(PaymentStatus.REFUNDED.name()));
    values.put(":refunding", s(PaymentStatus.REFUNDING.name()));
    values.put(":now", n(Long.toString(cmd.getNow().toEpochMilli())));
    values.put(":cancelStatus", s(cmd.getCancelStatus()));
    values.put(":cancelAmount", n(Long.toString(cmd.getCancelAmount())));
    values.put(":idempotencyKey", s(cmd.getIdempotencyKey()));
    values.put(":refundCompletedAt", n(Long.toString(cmd.getCanceledAt().toInstant().toEpochMilli())));
    values.put(":refundReason", s(cmd.getCancelReason()));
    values.put(":expectedRefundStatus", s(RefundStatus.REFUNDING.name()));
    values.put(":refundSucceeded", s(RefundStatus.SUCCEEDED.name()));
    values.put(":expectedVer", n(Long.toString(cmd.getExpectedVer())));
    values.put(":inc", n("1"));

    return values;
  }

  private Payment mapToPayment(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;

    String id = readS(attrs, PaymentConstants.ID);
    if (id == null || id.isBlank()) return null;

    return Payment.Builder.builder()
        // PK / status / timestamps / ver
        .id(id)
        .status(PaymentStatus.from(readS(attrs, PaymentConstants.STATUS)))
        .createdAt(readInstantEpochMillis(attrs, PaymentConstants.CREATED_AT))
        .updatedAt(readInstantEpochMillis(attrs, PaymentConstants.UPDATED_AT))
        .ver(readLong(attrs, PaymentConstants.VER))

        // product
        .productId(readS(attrs, PaymentConstants.PRODUCT_ID))
        .productQty(readLong(attrs, PaymentConstants.PRODUCT_QTY))

        // ledger
        .amount(readBigDecimal(attrs, PaymentConstants.AMOUNT))
        .currency(readS(attrs, PaymentConstants.CURRENCY))

        // pg
        .provider(PaymentProvider.from(readS(attrs, PaymentConstants.PROVIDER)))
        .paymentMethod(readS(attrs, PaymentConstants.PAYMENT_METHOD))
        .paymentIntentId(readS(attrs, PaymentConstants.PAYMENT_INTENT_ID))
        .receiptUrl(readS(attrs, PaymentConstants.RECEIPT_URL))
        .paymentKeyId(readS(attrs, PaymentConstants.PAYMENT_KEY_ID))
        .providerStatus(readS(attrs, PaymentConstants.PROVIDER_STATUS))
        .approvedAt(readInstantEpochMillis(attrs, PaymentConstants.APPROVED_AT))

        // refund
        .refundStatus(RefundStatus.from(readS(attrs, PaymentConstants.REFUND_STATUS)))
        .refundRequestedAt(readInstantEpochMillis(attrs, PaymentConstants.REFUND_REQUESTED_AT))
        .refundProcessedAt(readInstantEpochMillis(attrs, PaymentConstants.REFUND_PROCESSED_AT))
        .refundCompletedAt(readInstantEpochMillis(attrs, PaymentConstants.REFUND_COMPLETED_AT))
        .refundReason(readS(attrs, PaymentConstants.REFUND_REASON))

        .build();
  }

  private static String readS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String s = v.s();
    return (s == null || s.isBlank()) ? null : s;
  }

  private static Long readLong(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String n = v.n();
    if (n == null || n.isBlank()) return null;
    try {
      return Long.parseLong(n);
    } catch (Exception ignore) {
      return null;
    }
  }

  private static Instant readInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long ms = readLong(attrs, key);
    return ms == null ? null : Instant.ofEpochMilli(ms);
  }

  private static BigDecimal readBigDecimal(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null)
      return null;
    String n = v.n();
    if (n == null || n.isBlank())
      return null;
    try {
      return new BigDecimal(n);
    } catch (Exception ignore) {
      return null;
    }
  }
}

package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.PaymentTargetType;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentDdbConstants;
import com.memecommerce.payment.infra.constants.PaymentOutboxDdbConstants;
import com.memecommerce.payment.infra.mapper.PaymentDdbAttributeReader;
import com.memecommerce.payment.infra.mapper.PaymentItemMapper;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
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
  private final PaymentValidator validator;

  public PaymentTxnRepositoryImplV2(
      DynamoDbClient dynamoDbClient, String paymentTable, String outboxTable){
    this(dynamoDbClient, paymentTable, outboxTable, new PaymentValidator());
  }

  public PaymentTxnRepositoryImplV2(
      DynamoDbClient dynamoDbClient,
      String paymentTable,
      String outboxTable,
      PaymentValidator validator) {
    if (dynamoDbClient == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);

    if (paymentTable == null || paymentTable.isBlank())
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_TABLE, " (paymentTable)");

    if (outboxTable == null || outboxTable.isBlank())
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_TABLE, " (outboxTable)");
    if (validator == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT, "PaymentValidator");

    this.dynamoDbClient = dynamoDbClient;
    this.paymentTable = paymentTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  @Override
  public void confirmSync(Payment payment) {
    validator.validConfirmSync(payment);

    // 1) Payment 저장
    // - 최초 생성: attribute_not_exists(id)
    // - 재시도: status == PENDING AND paymentKeyId 동일일 때만 허용
    Put putPayment = Put.builder()
        .tableName(paymentTable)
        .item(toPaymentItem(payment))
        .conditionExpression(PaymentDdbConstants.CONDITION_CONFIRM_SYNC)
        .expressionAttributeNames(Map.of(
            PaymentDdbConstants.NAME_ID, PaymentDdbConstants.FIELD_ID,
            PaymentDdbConstants.NAME_STATUS, PaymentDdbConstants.FIELD_STATUS,
            PaymentDdbConstants.NAME_PAYMENT_KEY_ID, PaymentDdbConstants.FIELD_PAYMENT_KEY_ID
        ))
        .expressionAttributeValues(Map.of(
            PaymentDdbConstants.VALUE_PENDING_STATUS, s(PaymentStatus.PENDING.name()),
            PaymentDdbConstants.VALUE_PAYMENT_INTENT_ID, s(payment.getPaymentKeyId())
        ))
        .build();

    // 2) Payment outbox
    // - id = PAYMENT_CONFIRMED#orderId#paymentId (PaymentOutbox 내부 규칙)
    // - 여기서는 orderId == payment.getId() (pk 정책)로 간주
    PaymentOutbox outbox =
        PaymentOutbox.newPaymentConfirmed(
            payment.getId(), payment.getTargetType().getCode(), payment.getTargetId());

    Put putOutbox = Put.builder()
        .tableName(outboxTable)
        .item(toOutboxItem(outbox))
        .conditionExpression(PaymentOutboxDdbConstants.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(Map.of(
            PaymentOutboxDdbConstants.NAME_ID, PaymentOutboxDdbConstants.FIELD_ID))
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
  public void confirmAsync(String paymentId, String outboxId) {
    validator.validConfirmAsync(paymentId, outboxId);

    Instant now = Instant.now();

    // 1) Payment: PENDING -> SUCCEEDED (id == orderId 정책)
    Update updatePayment = Update.builder()
        .tableName(paymentTable)
        .key(pk(paymentId))
        .updateExpression(PaymentDdbConstants.UPDATE_PAYMENT_SUCCEEDED)
        .conditionExpression(PaymentDdbConstants.CONDITION_PENDING_PAYMENT_EXISTS)
        .expressionAttributeNames(Map.of(
            PaymentDdbConstants.NAME_ID, PaymentDdbConstants.FIELD_ID,
            PaymentDdbConstants.NAME_STATUS, PaymentDdbConstants.FIELD_STATUS,
            PaymentDdbConstants.NAME_UPDATED_AT, PaymentDdbConstants.FIELD_UPDATED_AT,
            PaymentDdbConstants.NAME_VER, PaymentDdbConstants.FIELD_VER
        ))
        .expressionAttributeValues(Map.of(
            PaymentDdbConstants.VALUE_NEXT_STATUS, s(PaymentStatus.SUCCEEDED.name()),
            PaymentDdbConstants.VALUE_PENDING_STATUS, s(PaymentStatus.PENDING.name()),
            PaymentDdbConstants.VALUE_NOW, n(now.toEpochMilli()),
            PaymentDdbConstants.VALUE_VER_INCREMENT, n(1L)
        ))
        .build();

    // 2) Outbox: PENDING -> DONE (id == outboxId)
    Update updateOutbox = Update.builder()
        .tableName(outboxTable)
        .key(pkOutbox(outboxId))
        .updateExpression(PaymentOutboxDdbConstants.UPDATE_STATUS_ONLY)
        .conditionExpression(PaymentOutboxDdbConstants.CONDITION_PENDING_EXISTS)
        .expressionAttributeNames(Map.of(
            PaymentOutboxDdbConstants.NAME_ID, PaymentOutboxDdbConstants.FIELD_ID,
            PaymentOutboxDdbConstants.NAME_STATUS, PaymentOutboxDdbConstants.FIELD_STATUS,
            PaymentOutboxDdbConstants.NAME_UPDATED_AT, PaymentOutboxDdbConstants.FIELD_UPDATED_AT,
            PaymentOutboxDdbConstants.NAME_VER, PaymentOutboxDdbConstants.FIELD_VER
        ))
        .expressionAttributeValues(Map.of(
            PaymentOutboxDdbConstants.VALUE_TO_STATUS, s(PaymentOutboxStatus.DONE.getCode()),
            PaymentOutboxDdbConstants.VALUE_EXPECTED_STATUS, s(PaymentOutboxStatus.PENDING.getCode()),
            PaymentOutboxDdbConstants.VALUE_NOW, n(now.toEpochMilli()),
            PaymentOutboxDdbConstants.VALUE_VER_INCREMENT, n(1L)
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
    validator.validRefund(cmd);

    // 1) 환불
    Map<String, String> keys = getRefundAttributeKeys();
    Map<String, AttributeValue> values = refundAttributeValues(cmd);

    Update updatePayment = Update.builder()
        .tableName(paymentTable)
        .key(pk(orderPaymentId(cmd.getOrderId())))
        .updateExpression(PaymentDdbConstants.UPDATE_REFUND)
        .conditionExpression(PaymentDdbConstants.CONDITION_REFUND)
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
              .key(Map.of(PaymentDdbConstants.FIELD_ID, s(orderPaymentId(cmd.getOrderId())))))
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
            .key(Map.of(PaymentDdbConstants.FIELD_ID, s(orderPaymentId(cmd.getOrderId())))))
        .item();
    if (items == null || items.isEmpty()) {
      return null;
    }
    String status = PaymentDdbAttributeReader.readS(items, PaymentDdbConstants.FIELD_STATUS);
    String refundStatus = PaymentDdbAttributeReader.readS(items, PaymentDdbConstants.FIELD_REFUND_STATUS);
    String idempotencyKey = PaymentDdbAttributeReader.readS(items, PaymentDdbConstants.FIELD_PAYMENT_INTENT_ID);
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
    m.put(PaymentDdbConstants.FIELD_ID, s(p.getId()));
    if (p.getTargetType() != null) {
      m.put(PaymentDdbConstants.FIELD_TARGET_TYPE, s(p.getTargetType().getCode()));
    }
    if (!isBlank(p.getTargetId())) {
      m.put(PaymentDdbConstants.FIELD_TARGET_ID, s(p.getTargetId()));
    }

    // status / timestamps / ver (버전은 Enhanced 전용이므로 low-level put에서는 직접 세팅 안 하는 편이 안전)
    if (p.getStatus() != null) m.put(PaymentDdbConstants.FIELD_STATUS, s(p.getStatus().name()));
    putInstantAsEpochMillis(m, PaymentDdbConstants.FIELD_CREATED_AT, p.getCreatedAt());
    putInstantAsEpochMillis(m, PaymentDdbConstants.FIELD_UPDATED_AT, p.getUpdatedAt());
    m.put(PaymentDdbConstants.FIELD_VER, n(defaultVer(p.getVer())));

    // product
    if (!isBlank(p.getProductId()))
      m.put(PaymentDdbConstants.FIELD_PRODUCT_ID, s(p.getProductId()));
    if (p.getproductQty() != null)
      m.put(PaymentDdbConstants.FIELD_PRODUCT_QTY, n(p.getproductQty()));

    // ledger
    if (p.getAmount() != null)
      m.put(PaymentDdbConstants.FIELD_AMOUNT, n(p.getAmount().toPlainString()));
    if (!isBlank(p.getCurrency()))
      m.put(PaymentDdbConstants.FIELD_CURRENCY, s(p.getCurrency()));

    // pg
    PaymentProvider provider = p.getProvider();
    if (provider != null) m.put(PaymentDdbConstants.FIELD_PROVIDER, s(provider.name()));
    if (!isBlank(p.getPaymentMethod()))
      m.put(PaymentDdbConstants.FIELD_PAYMENT_METHOD, s(p.getPaymentMethod()));
    if (!isBlank(p.getPaymentIntentId()))
      m.put(PaymentDdbConstants.FIELD_PAYMENT_INTENT_ID, s(p.getPaymentIntentId()));
    if (!isBlank(p.getReceiptUrl()))
      m.put(PaymentDdbConstants.FIELD_RECEIPT_URL, s(p.getReceiptUrl()));
    if (!isBlank(p.getPaymentKeyId()))
      m.put(PaymentDdbConstants.FIELD_PAYMENT_KEY_ID, s(p.getPaymentKeyId()));
    if (!isBlank(p.getProviderStatusCode()))
      m.put(PaymentDdbConstants.FIELD_PROVIDER_STATUS, s(p.getProviderStatusCode()));
    putInstantAsEpochMillis(m, PaymentDdbConstants.FIELD_APPROVED_AT, p.getApprovedAt());

    // refund fields (있으면 저장)
    if (p.getRefundStatus() != null) {
      m.put(PaymentDdbConstants.FIELD_REFUND_STATUS, s(p.getRefundStatus().name()));
    }
    putInstantAsEpochMillis(
        m, PaymentDdbConstants.FIELD_REFUND_REQUESTED_AT, p.getRefundRequestedAt());
    putInstantAsEpochMillis(
        m, PaymentDdbConstants.FIELD_REFUND_PROCESSED_AT, p.getRefundProcessedAt());
    putInstantAsEpochMillis(
        m, PaymentDdbConstants.FIELD_REFUND_COMPLETED_AT, p.getRefundCompletedAt());
    if (!isBlank(p.getRefundReason())) {
      m.put(PaymentDdbConstants.FIELD_REFUND_REASON, s(p.getRefundReason()));
    }

    return m;
  }

  private static Map<String, AttributeValue> toOutboxItem(PaymentOutbox o) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put(PaymentOutboxDdbConstants.FIELD_ID, s(o.getId()));
    m.put(PaymentOutboxDdbConstants.FIELD_EVENT_TYPE,
        s(enumName(o.getEventType(), PaymentOutboxEventType.PAYMENT_CONFIRMED.name())));
    m.put(PaymentOutboxDdbConstants.FIELD_STATUS,
        s(enumName(o.getStatus(), PaymentOutboxStatus.PENDING.name())));
    putInstantAsEpochMillis(m, PaymentOutboxDdbConstants.FIELD_CREATED_AT, o.getCreatedAt());
    putInstantAsEpochMillis(m, PaymentOutboxDdbConstants.FIELD_UPDATED_AT, o.getUpdatedAt());
    m.put(PaymentOutboxDdbConstants.FIELD_VER, n(defaultVer(o.getVer())));
    m.put(PaymentOutboxDdbConstants.FIELD_PAYMENT_ID, s(o.getPaymentId()));
    m.put(PaymentOutboxDdbConstants.FIELD_TARGET_TYPE, s(o.getTargetType()));
    m.put(PaymentOutboxDdbConstants.FIELD_TARGET_ID, s(o.getTargetId()));
    m.put(PaymentOutboxDdbConstants.FIELD_ORDER_ID, s(o.getOrderId()));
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

  private static Long defaultVer(Long ver) {
    return ver == null ? 0L : ver;
  }

  private Map<String, AttributeValue> pk(String paymentId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentDdbConstants.FIELD_ID, s(paymentId));
    return key;
  }

  private static String orderPaymentId(String orderId) {
    return PaymentTargetType.paymentId(PaymentTargetType.ORDER, orderId);
  }

  private Map<String, AttributeValue> pkOutbox(String outboxId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentOutboxDdbConstants.FIELD_ID, s(outboxId));
    return key;
  }

  private Map<String, String> getRefundAttributeKeys() {
    Map<String, String> keys = new HashMap<>();

    keys.put(PaymentDdbConstants.NAME_ID, PaymentDdbConstants.FIELD_ID);
    keys.put(PaymentDdbConstants.NAME_STATUS, PaymentDdbConstants.FIELD_STATUS);
    keys.put(PaymentDdbConstants.NAME_UPDATED_AT, PaymentDdbConstants.FIELD_UPDATED_AT);
    keys.put(PaymentDdbConstants.NAME_PROVIDER_STATUS, PaymentDdbConstants.FIELD_PROVIDER_STATUS);
    keys.put(PaymentDdbConstants.NAME_AMOUNT, PaymentDdbConstants.FIELD_AMOUNT);
    keys.put(PaymentDdbConstants.NAME_PAYMENT_INTENT_ID, PaymentDdbConstants.FIELD_PAYMENT_INTENT_ID);
    keys.put(PaymentDdbConstants.NAME_REFUND_STATUS, PaymentDdbConstants.FIELD_REFUND_STATUS);
    keys.put(PaymentDdbConstants.NAME_REFUND_COMPLETED_AT, PaymentDdbConstants.FIELD_REFUND_COMPLETED_AT);
    keys.put(PaymentDdbConstants.NAME_REFUND_REASON, PaymentDdbConstants.FIELD_REFUND_REASON);
    keys.put(PaymentDdbConstants.NAME_VER, PaymentDdbConstants.FIELD_VER);

    return keys;
  }

  private Map<String, AttributeValue> refundAttributeValues(RefundPaymentTxnCommand cmd){
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PaymentDdbConstants.VALUE_REFUNDED_STATUS, s(PaymentStatus.REFUNDED.name()));
    values.put(PaymentDdbConstants.VALUE_PAYMENT_REFUNDING_STATUS, s(PaymentStatus.REFUNDING.name()));
    values.put(PaymentDdbConstants.VALUE_REFUNDING_STATUS, s(RefundStatus.REFUNDING.name()));
    values.put(PaymentDdbConstants.VALUE_NOW, n(Long.toString(cmd.getNow().toEpochMilli())));
    values.put(PaymentDdbConstants.VALUE_CANCEL_STATUS, s(cmd.getCancelStatus()));
    values.put(PaymentDdbConstants.VALUE_CANCEL_AMOUNT, n(Long.toString(cmd.getCancelAmount())));
    values.put(PaymentDdbConstants.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()));
    values.put(
        PaymentDdbConstants.VALUE_REFUND_COMPLETED_AT,
        n(Long.toString(cmd.getCanceledAt().toInstant().toEpochMilli())));
    values.put(PaymentDdbConstants.VALUE_REFUND_REASON, s(cmd.getCancelReason()));
    values.put(PaymentDdbConstants.VALUE_REFUND_SUCCEEDED_STATUS, s(RefundStatus.SUCCEEDED.name()));
    values.put(PaymentDdbConstants.VALUE_EXPECTED_VER, n(Long.toString(cmd.getExpectedVer())));
    values.put(PaymentDdbConstants.VALUE_VER_INCREMENT, n("1"));

    return values;
  }

  private Payment mapToPayment(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;
    if (PaymentDdbAttributeReader.readS(attrs, PaymentDdbConstants.FIELD_ID) == null) return null;
    return PaymentItemMapper.toDomain(attrs);
  }
}

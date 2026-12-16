package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentDdbExpressions;
import com.memecommerce.payment.infra.constants.PaymentDdbTokens;
import com.memecommerce.payment.infra.constants.PaymentOutboxDdbConstants;
import com.memecommerce.payment.infra.ddb.mapper.PaymentItemMapper;
import com.memecommerce.payment.infra.ddb.schema.PaymentDdbSchema;
import com.memecommerce.payment.infra.mapper.PaymentDdbAttributeReader;
import com.memecommerce.payment.infra.outbox.PaymentOutbox;
import com.memecommerce.payment.infra.outbox.PaymentOutboxEventType;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.infra.validator.PaymentValidator;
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

public class PaymentTxnDdbAdapterV2 {

  private final DynamoDbClient dynamoDbClient;
  private final String paymentTable;
  private final String outboxTable;
  private final PaymentValidator validator;

  public PaymentTxnDdbAdapterV2(
      DynamoDbClient dynamoDbClient, String paymentTable, String outboxTable) {
    this(dynamoDbClient, paymentTable, outboxTable, new PaymentValidator());
  }

  public PaymentTxnDdbAdapterV2(
      DynamoDbClient dynamoDbClient,
      String paymentTable,
      String outboxTable,
      PaymentValidator validator) {
    if (dynamoDbClient == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);

    if (paymentTable == null || paymentTable.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE, " (paymentTable)");

    if (outboxTable == null || outboxTable.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE, " (outboxTable)");
    if (validator == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT, "PaymentValidator");

    this.dynamoDbClient = dynamoDbClient;
    this.paymentTable = paymentTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public void createTarget(Payment payment) {
    validator.validCreate(payment);

    Put putPayment =
        Put.builder()
            .tableName(paymentTable)
            .item(toPaymentItem(payment))
            .conditionExpression(PaymentDdbExpressions.CONDITION_ID_NOT_EXISTS)
            .expressionAttributeNames(Map.of(PaymentDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID))
            .build();

    PaymentOutbox outbox =
        PaymentOutbox.newPaymentConfirmed(
            payment.getId(),
            payment.getItemTargetType().getCode(),
            payment.getTargetItemId(),
            payment.getTargetId(),
            payment.getSub(),
            payment.getPaymentIntentId(),
            payment.getCreatedAt());

    Put putOutbox =
        Put.builder()
            .tableName(outboxTable)
            .item(toOutboxItem(outbox, payment.getAmount().toPlainString(), payment.getCurrency()))
            .conditionExpression(PaymentOutboxDdbConstants.CONDITION_ID_NOT_EXISTS)
            .expressionAttributeNames(
                Map.of(PaymentOutboxDdbConstants.NAME_ID, PaymentOutboxDdbConstants.FIELD_ID))
            .build();

    dynamoDbClient.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder().put(putPayment).build(),
                TransactWriteItem.builder().put(putOutbox).build())
            .build());
  }

  public void confirmSync(Payment payment) {
    validator.validConfirmSync(payment);
    if (payment.getItemTargetType() == PaymentItemTargetType.ORDER) {
      Payment existing = findPaymentByOrderId(payment.getTargetId());
      if (existing != null) {
        requireSameConfirmation(existing, payment);
        return;
      }
    }

    Put putPayment =
        Put.builder()
            .tableName(paymentTable)
            .item(toPaymentItem(payment))
            .conditionExpression(PaymentDdbExpressions.CONDITION_CONFIRM_SYNC)
            .expressionAttributeNames(
                Map.of(
                    PaymentDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID,
                    PaymentDdbTokens.NAME_STATUS, PaymentDdbSchema.FIELD_STATUS,
                    PaymentDdbTokens.NAME_PAYMENT_KEY_ID, PaymentDdbSchema.FIELD_PAYMENT_KEY_ID,
                    PaymentDdbTokens.NAME_PAYMENT_INTENT_ID,
                        PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID))
            .expressionAttributeValues(
                Map.of(
                    PaymentDdbTokens.VALUE_PENDING_STATUS, s(PaymentStatus.PENDING.name()),
                    PaymentDdbTokens.VALUE_PAYMENT_KEY_ID, s(payment.getPaymentKeyId()),
                    PaymentDdbTokens.VALUE_PAYMENT_INTENT_ID, s(payment.getPaymentIntentId())))
            .build();

    PaymentOutbox outbox =
        PaymentOutbox.newPaymentConfirmed(
            payment.getId(),
            payment.getItemTargetType().getCode(),
            payment.getTargetItemId(),
            payment.getTargetId(),
            payment.getSub(),
            payment.getPaymentIntentId(),
            payment.getCreatedAt());

    Put putOutbox =
        Put.builder()
            .tableName(outboxTable)
            .item(toOutboxItem(outbox, payment.getAmount().toPlainString(), payment.getCurrency()))
            .conditionExpression(PaymentOutboxDdbConstants.CONDITION_ID_NOT_EXISTS)
            .expressionAttributeNames(
                Map.of(PaymentOutboxDdbConstants.NAME_ID, PaymentOutboxDdbConstants.FIELD_ID))
            .build();

    if (payment.getItemTargetType() == PaymentItemTargetType.ORDER) {
      putPayment =
          Put.builder()
              .tableName(paymentTable)
              .item(toPaymentItem(payment))
              .conditionExpression("attribute_not_exists(id)")
              .build();
    }

    // 3) 결제 트랜잭션 저장
    TransactWriteItemsRequest req =
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder().put(putPayment).build(),
                TransactWriteItem.builder().put(putOutbox).build())
            .build();

    try {
      dynamoDbClient.transactWriteItems(req);
    } catch (TransactionCanceledException e) {
      if (payment.getItemTargetType() != PaymentItemTargetType.ORDER) throw e;
      Payment existing = findPaymentByOrderId(payment.getTargetId());
      if (existing == null) throw e;
      requireSameConfirmation(existing, payment);
    }
  }

  public void confirmAsync(String paymentId, String outboxId, Instant now) {
    validator.validConfirmAsync(paymentId, outboxId);

    java.util.Objects.requireNonNull(now, "결제 처리 시각은 필수입니다.");

    Update updatePayment =
        Update.builder()
            .tableName(paymentTable)
            .key(pk(paymentId))
            .updateExpression(PaymentDdbExpressions.UPDATE_PAYMENT_SUCCEEDED)
            .conditionExpression(PaymentDdbExpressions.CONDITION_PENDING_PAYMENT_EXISTS)
            .expressionAttributeNames(
                Map.of(
                    PaymentDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID,
                    PaymentDdbTokens.NAME_STATUS, PaymentDdbSchema.FIELD_STATUS,
                    PaymentDdbTokens.NAME_UPDATED_AT, PaymentDdbSchema.FIELD_UPDATED_AT,
                    PaymentDdbTokens.NAME_VER, PaymentDdbSchema.FIELD_VER))
            .expressionAttributeValues(
                Map.of(
                    PaymentDdbTokens.VALUE_NEXT_STATUS, s(PaymentStatus.SUCCEEDED.name()),
                    PaymentDdbTokens.VALUE_PENDING_STATUS, s(PaymentStatus.PENDING.name()),
                    PaymentDdbTokens.VALUE_SUCCEEDED_STATUS, s(PaymentStatus.SUCCEEDED.name()),
                    PaymentDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
                    PaymentDdbTokens.VALUE_VER_INCREMENT, n(1L)))
            .build();

    try {
      TransactWriteItemsRequest req =
          TransactWriteItemsRequest.builder()
              .transactItems(TransactWriteItem.builder().update(updatePayment).build())
              .build();

      dynamoDbClient.transactWriteItems(req);

    } catch (ConditionalCheckFailedException | TransactionCanceledException ex) {
      // 조건부 갱신 실패는 결제 상태 충돌로 처리한다.
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  public Payment refund(RefundPaymentTxnCommand cmd) {
    validator.validRefund(cmd);

    Payment before = findPaymentByOrderId(cmd.getOrderId());
    if (before == null) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }

    // 1) 환불 상태 변경 요청과 완료 Outbox 구성
    Map<String, String> keys = getRefundAttributeKeys();
    Map<String, AttributeValue> values = refundAttributeValues(cmd);

    Update updatePayment =
        Update.builder()
            .tableName(paymentTable)
            .key(pk(orderPaymentId(cmd.getOrderId())))
            .updateExpression(PaymentDdbExpressions.UPDATE_REFUND)
            .conditionExpression(PaymentDdbExpressions.CONDITION_REFUND)
            .expressionAttributeNames(keys)
            .expressionAttributeValues(values)
            .build();

    PaymentOutbox completedOutbox =
        PaymentOutbox.newOrderRefundCompleted(
            before.getId(),
            before.getItemTargetType().getCode(),
            before.getTargetItemId(),
            cmd.getOrderId(),
            before.getSub(),
            cmd.getIdempotencyKey(),
            cmd.getNow());
    Put putCompletedOutbox =
        Put.builder()
            .tableName(outboxTable)
            .item(
                toOutboxItem(
                    completedOutbox, Long.toString(cmd.getCancelAmount()), before.getCurrency()))
            .conditionExpression(PaymentOutboxDdbConstants.CONDITION_ID_NOT_EXISTS)
            .expressionAttributeNames(
                Map.of(PaymentOutboxDdbConstants.NAME_ID, PaymentOutboxDdbConstants.FIELD_ID))
            .build();

    // 2) 결제 상태와 환불 완료 Outbox를 함께 저장
    try {
      TransactWriteItemsRequest req =
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updatePayment).build(),
                  TransactWriteItem.builder().put(putCompletedOutbox).build())
              .build();

      dynamoDbClient.transactWriteItems(req);

      // 3) 트랜잭션 저장 후 결제 정보를 다시 조회
      Map<String, AttributeValue> items =
          dynamoDbClient
              .getItem(
                  g ->
                      g.tableName(paymentTable)
                          .key(
                              Map.of(
                                  PaymentDdbSchema.FIELD_ID, s(orderPaymentId(cmd.getOrderId())))))
              .item();
      return mapToPayment(items);
    } catch (ConditionalCheckFailedException | TransactionCanceledException ex) {
      Payment current = findRefundedPayment(cmd);
      if (current != null) {
        return current;
      }
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  private static void requireSameConfirmation(Payment existing, Payment requested) {
    if (existing.getItemTargetType() != PaymentItemTargetType.ORDER
        || (existing.getStatus() != PaymentStatus.PENDING
            && existing.getStatus() != PaymentStatus.SUCCEEDED)
        || !java.util.Objects.equals(existing.getPaymentIntentId(), requested.getPaymentIntentId())
        || !java.util.Objects.equals(existing.getPaymentKeyId(), requested.getPaymentKeyId())
        || existing.getAmount().compareTo(requested.getAmount()) != 0
        || !java.util.Objects.equals(existing.getCurrency(), requested.getCurrency())
        || existing.getProvider() != requested.getProvider())
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
  }

  private Payment findPaymentByOrderId(String orderId) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                g ->
                    g.tableName(paymentTable)
                        .key(Map.of(PaymentDdbSchema.FIELD_ID, s(orderPaymentId(orderId))))
                        .consistentRead(true))
            .item();
    return item == null || item.isEmpty() ? null : mapToPayment(item);
  }

  private Payment findRefundedPayment(RefundPaymentTxnCommand cmd) {
    Map<String, AttributeValue> items =
        dynamoDbClient
            .getItem(
                g ->
                    g.tableName(paymentTable)
                        .key(
                            Map.of(PaymentDdbSchema.FIELD_ID, s(orderPaymentId(cmd.getOrderId())))))
            .item();
    if (items == null || items.isEmpty()) {
      return null;
    }
    String status = PaymentDdbAttributeReader.readS(items, PaymentDdbSchema.FIELD_STATUS);
    String refundStatus =
        PaymentDdbAttributeReader.readS(items, PaymentDdbSchema.FIELD_REFUND_STATUS);
    String idempotencyKey =
        PaymentDdbAttributeReader.readS(items, PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID);
    boolean sameIdempotencyKey =
        cmd.getIdempotencyKey() != null && cmd.getIdempotencyKey().equals(idempotencyKey);
    boolean refunded =
        PaymentStatus.REFUNDED.name().equals(status)
            && RefundStatus.SUCCEEDED.name().equals(refundStatus);
    return sameIdempotencyKey && refunded ? mapToPayment(items) : null;
  }

  private static Map<String, AttributeValue> toPaymentItem(Payment p) {
    Map<String, AttributeValue> m = new HashMap<>();

    // 결제 기본 키
    m.put(PaymentDdbSchema.FIELD_ID, s(p.getId()));
    if (p.getItemTargetType() != null) {
      m.put(PaymentDdbSchema.FIELD_ITEM_TARGET_TYPE, s(p.getItemTargetType().getCode()));
    }
    if (!isBlank(p.getTargetId())) {
      m.put(PaymentDdbSchema.FIELD_TARGET_ID, s(p.getTargetId()));
    }
    if (!isBlank(p.getSub())) {
      m.put(PaymentDdbSchema.FIELD_SUB, s(p.getSub()));
    }

    // 결제 상태, 기록 시각과 버전을 직접 저장한다.
    if (p.getStatus() != null) m.put(PaymentDdbSchema.FIELD_STATUS, s(p.getStatus().name()));
    putInstantAsEpochMillis(m, PaymentDdbSchema.FIELD_CREATED_AT, p.getCreatedAt());
    putInstantAsEpochMillis(m, PaymentDdbSchema.FIELD_UPDATED_AT, p.getUpdatedAt());
    m.put(PaymentDdbSchema.FIELD_VER, n(defaultVer(p.getVer())));

    // 결제 대상 상품 정보
    if (!isBlank(p.getTargetItemId()))
      m.put(PaymentDdbSchema.FIELD_TARGET_ITEM_ID, s(p.getTargetItemId()));
    if (p.getProductQty() != null) m.put(PaymentDdbSchema.FIELD_PRODUCT_QTY, n(p.getProductQty()));

    // 거래 기록
    if (p.getAmount() != null)
      m.put(PaymentDdbSchema.FIELD_AMOUNT, n(p.getAmount().toPlainString()));
    if (!isBlank(p.getCurrency())) m.put(PaymentDdbSchema.FIELD_CURRENCY, s(p.getCurrency()));

    // 결제 제공자 정보
    PaymentProvider provider = p.getProvider();
    if (provider != null) m.put(PaymentDdbSchema.FIELD_PROVIDER, s(provider.name()));
    if (!isBlank(p.getPaymentMethod()))
      m.put(PaymentDdbSchema.FIELD_PAYMENT_METHOD, s(p.getPaymentMethod()));
    if (!isBlank(p.getPaymentIntentId()))
      m.put(PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID, s(p.getPaymentIntentId()));
    if (!isBlank(p.getReceiptUrl()))
      m.put(PaymentDdbSchema.FIELD_RECEIPT_URL, s(p.getReceiptUrl()));
    if (!isBlank(p.getPaymentKeyId()))
      m.put(PaymentDdbSchema.FIELD_PAYMENT_KEY_ID, s(p.getPaymentKeyId()));
    if (!isBlank(p.getProviderStatusCode()))
      m.put(PaymentDdbSchema.FIELD_PROVIDER_STATUS, s(p.getProviderStatusCode()));
    putInstantAsEpochMillis(m, PaymentDdbSchema.FIELD_APPROVED_AT, p.getApprovedAt());

    // 환불 정보
    if (p.getRefundStatus() != null) {
      m.put(PaymentDdbSchema.FIELD_REFUND_STATUS, s(p.getRefundStatus().name()));
    }
    putInstantAsEpochMillis(
        m, PaymentDdbSchema.FIELD_REFUND_REQUESTED_AT, p.getRefundRequestedAt());
    putInstantAsEpochMillis(
        m, PaymentDdbSchema.FIELD_REFUND_PROCESSED_AT, p.getRefundProcessedAt());
    putInstantAsEpochMillis(
        m, PaymentDdbSchema.FIELD_REFUND_COMPLETED_AT, p.getRefundCompletedAt());
    if (!isBlank(p.getRefundReason())) {
      m.put(PaymentDdbSchema.FIELD_REFUND_REASON, s(p.getRefundReason()));
    }

    return m;
  }

  private static Map<String, AttributeValue> toOutboxItem(
      PaymentOutbox o, String amount, String currency) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put(PaymentOutboxDdbConstants.FIELD_ID, s(o.getId()));
    m.put(
        PaymentOutboxDdbConstants.FIELD_EVENT_TYPE,
        s(enumName(o.getEventType(), PaymentOutboxEventType.PAYMENT_CONFIRMED.name())));
    m.put(
        PaymentOutboxDdbConstants.FIELD_STATUS,
        s(enumName(o.getStatus(), PaymentOutboxStatus.PENDING.name())));
    putInstantAsEpochMillis(m, PaymentOutboxDdbConstants.FIELD_CREATED_AT, o.getCreatedAt());
    putInstantAsEpochMillis(m, PaymentOutboxDdbConstants.FIELD_UPDATED_AT, o.getUpdatedAt());
    m.put(PaymentOutboxDdbConstants.FIELD_VER, n(defaultVer(o.getVer())));
    m.put(PaymentOutboxDdbConstants.FIELD_PAYMENT_ID, s(o.getPaymentId()));
    // 1) 후속 알림은 결제 상태 재조회 대신 이벤트 시점의 금액을 사용한다.
    m.put("amount", s(amount));
    if (!isBlank(currency)) m.put("currency", s(currency));
    m.put(PaymentOutboxDdbConstants.FIELD_TARGET_TYPE, s(o.getTargetType()));
    m.put(PaymentOutboxDdbConstants.FIELD_TARGET_ID, s(o.getTargetId()));
    m.put(PaymentOutboxDdbConstants.FIELD_ORDER_ID, s(o.getOrderId()));
    if (!isBlank(o.getOrderedSub()))
      m.put(PaymentOutboxDdbConstants.FIELD_ORDERED_SUB, s(o.getOrderedSub()));
    if (!isBlank(o.getIdempotencyKey()))
      m.put(PaymentOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY, s(o.getIdempotencyKey()));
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
    key.put(PaymentDdbSchema.FIELD_ID, s(paymentId));
    return key;
  }

  private static String orderPaymentId(String orderId) {
    if (orderId != null && orderId.contains("#")) {
      return orderId;
    }
    return "ORDER#" + orderId;
  }

  private Map<String, AttributeValue> pkOutbox(String outboxId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentOutboxDdbConstants.FIELD_ID, s(outboxId));
    return key;
  }

  private Map<String, String> getRefundAttributeKeys() {
    Map<String, String> keys = new HashMap<>();

    keys.put(PaymentDdbTokens.NAME_ID, PaymentDdbSchema.FIELD_ID);
    keys.put(PaymentDdbTokens.NAME_STATUS, PaymentDdbSchema.FIELD_STATUS);
    keys.put(PaymentDdbTokens.NAME_UPDATED_AT, PaymentDdbSchema.FIELD_UPDATED_AT);
    keys.put(PaymentDdbTokens.NAME_PROVIDER_STATUS, PaymentDdbSchema.FIELD_PROVIDER_STATUS);
    keys.put(PaymentDdbTokens.NAME_AMOUNT, PaymentDdbSchema.FIELD_AMOUNT);
    keys.put(PaymentDdbTokens.NAME_PAYMENT_INTENT_ID, PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID);
    keys.put(PaymentDdbTokens.NAME_REFUND_STATUS, PaymentDdbSchema.FIELD_REFUND_STATUS);
    keys.put(PaymentDdbTokens.NAME_REFUND_COMPLETED_AT, PaymentDdbSchema.FIELD_REFUND_COMPLETED_AT);
    keys.put(PaymentDdbTokens.NAME_REFUND_REASON, PaymentDdbSchema.FIELD_REFUND_REASON);
    keys.put(PaymentDdbTokens.NAME_VER, PaymentDdbSchema.FIELD_VER);

    return keys;
  }

  private Map<String, AttributeValue> refundAttributeValues(RefundPaymentTxnCommand cmd) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PaymentDdbTokens.VALUE_REFUNDED_STATUS, s(PaymentStatus.REFUNDED.name()));
    values.put(PaymentDdbTokens.VALUE_PAYMENT_REFUNDING_STATUS, s(PaymentStatus.REFUNDING.name()));
    values.put(PaymentDdbTokens.VALUE_REFUNDING_STATUS, s(RefundStatus.REFUNDING.name()));
    values.put(PaymentDdbTokens.VALUE_NOW, n(Long.toString(cmd.getNow().toEpochMilli())));
    values.put(PaymentDdbTokens.VALUE_CANCEL_STATUS, s(cmd.getCancelStatus()));
    values.put(PaymentDdbTokens.VALUE_CANCEL_AMOUNT, n(Long.toString(cmd.getCancelAmount())));
    values.put(PaymentDdbTokens.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()));
    values.put(
        PaymentDdbTokens.VALUE_REFUND_COMPLETED_AT,
        n(Long.toString(cmd.getCanceledAt().toInstant().toEpochMilli())));
    values.put(PaymentDdbTokens.VALUE_REFUND_REASON, s(cmd.getCancelReason()));
    values.put(PaymentDdbTokens.VALUE_REFUND_SUCCEEDED_STATUS, s(RefundStatus.SUCCEEDED.name()));
    values.put(PaymentDdbTokens.VALUE_EXPECTED_VER, n(Long.toString(cmd.getExpectedVer())));
    values.put(PaymentDdbTokens.VALUE_VER_INCREMENT, n("1"));

    return values;
  }

  private Payment mapToPayment(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;
    if (PaymentDdbAttributeReader.readS(attrs, PaymentDdbSchema.FIELD_ID) == null) return null;
    return PaymentItemMapper.toDomain(attrs);
  }
}

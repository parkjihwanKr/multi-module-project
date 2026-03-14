package com.memecommerce.payment.infra.repository;

import static com.memecommerce.payment.infra.constants.PaymentConstants.AMOUNT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.APPROVED_AT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.CREATED_AT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.CURRENCY;
import static com.memecommerce.payment.infra.constants.PaymentConstants.ID;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PAYMENT_INTENT_ID;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PAYMENT_KEY_ID;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PAYMENT_METHOD;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PRODUCT_ID;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PRODUCT_QTY;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PROVIDER;
import static com.memecommerce.payment.infra.constants.PaymentConstants.PROVIDER_STATUS;
import static com.memecommerce.payment.infra.constants.PaymentConstants.RECEIPT_URL;
import static com.memecommerce.payment.infra.constants.PaymentConstants.REFUND_COMPLETED_AT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.REFUND_PROCESSED_AT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.REFUND_REASON;
import static com.memecommerce.payment.infra.constants.PaymentConstants.REFUND_REQUESTED_AT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.REFUND_STATUS;
import static com.memecommerce.payment.infra.constants.PaymentConstants.STATUS;
import static com.memecommerce.payment.infra.constants.PaymentConstants.UPDATED_AT;
import static com.memecommerce.payment.infra.constants.PaymentConstants.VER;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PaymentAtomicRepositoryImplV1 implements PaymentAtomicRepositoryV1 {

  private final String paymentTable;
  private final DynamoDbClient dynamoDbClient;

  public PaymentAtomicRepositoryImplV1(DynamoDbClient dynamoDbClient, String paymentTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.paymentTable = paymentTable;
  }

  @Override
  public Payment markRefunding(String id, Long expectedVer, Instant now, String updatedIntentKey) {
    // 1) 아이디 검증
    if (id == null || id.isEmpty())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, id);
    if (expectedVer == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "ver");
    if (now == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "now");

    // 2) UpdateRequest
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(paymentTable)
        .key(pk(id))
        .updateExpression(
            "SET #status =: pRefunding, #refundStatus = :refunding,"
                + " #paymentIntentId = :paymentIntentId, #updatedAt = :now,"
                + " #refundRequestedAt = :now, #ver = #ver + :inc")
        .conditionExpression(
            "attribute_exists(#id) " +
                "AND #status <> :pending " +
                "AND #refundStatus <> :none " +
                "AND #refundStatus <> :succeeded " +
                "AND #ver = :expectedVer")
        .expressionAttributeNames(Map.of(
            "#id", ID,
            "#status", STATUS,
            "#refundStatus", REFUND_STATUS,
            "#ver", VER,
            "#updatedAt", UPDATED_AT,
            "#refundRequestedAt", REFUND_REQUESTED_AT,
            "#paymentIntentId", PAYMENT_INTENT_ID))
        .expressionAttributeValues(Map.of(
            ":refunding", AttributeValue.fromS(RefundStatus.REFUNDING.getCode()),
            ":pRefunding", AttributeValue.fromS(PaymentStatus.REFUNDING.getCode()),
            ":pending", AttributeValue.fromS(PaymentStatus.PENDING.getCode()),
            ":none", AttributeValue.fromS(RefundStatus.NONE.getCode()),
            ":succeeded", AttributeValue.fromS(RefundStatus.SUCCEEDED.getCode()),
            ":expectedVer", AttributeValue.fromN(Long.toString(expectedVer)),
            ":paymentIntentId", AttributeValue.fromS(updatedIntentKey),
            ":inc", AttributeValue.fromN("1"),
            ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli()))
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return mapToPayment(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    }
  }

  private Map<String, AttributeValue> pk(String id) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(ID, AttributeValue.fromS(id));
    return key;
  }

  private Payment mapToPayment(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty())
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);

    String id = getS(attrs, ID);
    if (id == null || id.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);

    // core
    String statusCode = getS(attrs, STATUS);
    PaymentStatus status = PaymentStatus.parsePaymentStatus(statusCode);

    Instant createdAt = getInstantEpochMillis(attrs, CREATED_AT);
    Instant updatedAt = getInstantEpochMillis(attrs, UPDATED_AT);
    Long ver = getNLong(attrs, VER);

    // order/product
    String productId = getS(attrs, PRODUCT_ID);
    Long productQty = getNLong(attrs, PRODUCT_QTY);

    // ledger
    BigDecimal amount = getBigDecimal(attrs, AMOUNT);
    String currency = getS(attrs, CURRENCY);

    // pg
    String providerCode = getS(attrs, PROVIDER);
    PaymentProvider provider = PaymentProvider.parsePaymentProvider(providerCode);

    String paymentMethod = getS(attrs, PAYMENT_METHOD);
    String paymentIntentId = getS(attrs, PAYMENT_INTENT_ID);
    String receiptUrl = getS(attrs, RECEIPT_URL);
    String paymentKeyId = getS(attrs, PAYMENT_KEY_ID);
    String providerStatus = getS(attrs, PROVIDER_STATUS);
    Instant approvedAt = getInstantEpochMillis(attrs, APPROVED_AT);

    // refund
    String refundStatusCode = getS(attrs, REFUND_STATUS);
    RefundStatus refundStatus = RefundStatus.parseRefundStatus(refundStatusCode);

    Instant refundRequestedAt = getInstantEpochMillis(attrs, REFUND_REQUESTED_AT);
    Instant refundProcessedAt = getInstantEpochMillis(attrs, REFUND_PROCESSED_AT);
    Instant refundCompletedAt = getInstantEpochMillis(attrs, REFUND_COMPLETED_AT);
    String refundReason = getS(attrs, REFUND_REASON);

    return Payment.Builder.builder()
        .id(id)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .productId(productId)
        .productQty(productQty)
        .amount(amount)
        .currency(currency)
        .provider(provider)
        .paymentMethod(paymentMethod)
        .paymentIntentId(paymentIntentId)
        .receiptUrl(receiptUrl)
        .paymentKeyId(paymentKeyId)
        .providerStatus(providerStatus)
        .approvedAt(approvedAt)
        .refundStatus(refundStatus)
        .refundRequestedAt(refundRequestedAt)
        .refundProcessedAt(refundProcessedAt)
        .refundCompletedAt(refundCompletedAt)
        .refundReason(refundReason)
        .build();
  }

  private static String getS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String s = v.s();
    return (s == null || s.isBlank()) ? null : s;
  }

  private static Long getNLong(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String n = v.n();
    if (n == null || n.isBlank()) return null;
    try {
      return Long.parseLong(n);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static BigDecimal getBigDecimal(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String n = v.n();
    if (n == null || n.isBlank()) return null;
    try {
      return new BigDecimal(n);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static Instant getInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long ms = getNLong(attrs, key);
    return ms == null ? null : Instant.ofEpochMilli(ms);
  }
}

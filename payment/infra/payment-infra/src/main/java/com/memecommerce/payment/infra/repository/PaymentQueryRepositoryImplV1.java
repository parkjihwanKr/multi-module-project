package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.ddb.mapper.PaymentItemMapper;
import com.memecommerce.payment.infra.ddb.support.PaymentRepositorySupport;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PaymentQueryRepositoryImplV1 implements PaymentQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String paymentTable;
  private final PaymentValidator validator;

  public PaymentQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String paymentTable, PaymentValidator validator) {
    if (dynamoDbClient == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_ENH_DDB);
    if (paymentTable == null || paymentTable.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_TABLE);
    if (validator == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT, "PaymentValidator");

    this.dynamoDbClient = dynamoDbClient;
    this.paymentTable = paymentTable;
    this.validator = validator;
  }

  @Override
  public Optional<Payment> getPaymentWithVerById(String orderId) {
    validator.validGetPaymentWithVerById(orderId);
    return getByPaymentId(orderPaymentId(orderId))
        .or(() -> getByPaymentId(orderId));
  }

  @Override
  public Optional<Payment> getPaymentWithVerByTarget(PaymentItemTargetType targetType, String targetId) {
    validator.validGetPaymentWithVerByTarget(targetType, targetId);
    return getByPaymentId(orderPaymentId(targetId));
  }

  @Override
  public Optional<Payment> getByIdentityId(String orderId, String paymentIntentKey) {
    validator.validGetByIdentityId(orderId, paymentIntentKey);
    return getPaymentWithVerById(orderId)
        .filter(payment -> paymentIntentKey.equals(payment.getPaymentIntentId()));
  }

  private Optional<Payment> getByPaymentId(String paymentId) {
    Map<String, AttributeValue> item = dynamoDbClient.getItem(g -> g
            .tableName(paymentTable)
            .key(PaymentRepositorySupport.pk(paymentId)))
        .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(PaymentItemMapper.toDomain(item));
  }

  private static String orderPaymentId(String orderId) {
    if (orderId != null && orderId.contains("#")) {
      return orderId;
    }
    return "ORDER#" + orderId;
  }
}

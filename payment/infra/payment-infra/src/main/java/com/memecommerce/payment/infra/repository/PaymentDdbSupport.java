package com.memecommerce.payment.infra.repository;

import com.memecommerce.payment.infra.constants.PaymentDdbConstants;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

final class PaymentDdbSupport {
  private PaymentDdbSupport() {}

  static Map<String, AttributeValue> pk(String paymentId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(PaymentDdbConstants.FIELD_ID, s(paymentId));
    return key;
  }

  static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }
}

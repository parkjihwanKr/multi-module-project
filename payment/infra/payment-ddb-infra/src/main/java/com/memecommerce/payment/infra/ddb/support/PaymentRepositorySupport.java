package com.memecommerce.payment.infra.ddb.support;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.ddb.schema.PaymentDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PaymentRepositorySupport {
  private PaymentRepositorySupport(){}

  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);

    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new PaymentCustomException(PaymentExceptionCode.CONFLICT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    return Map.of(PaymentDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}

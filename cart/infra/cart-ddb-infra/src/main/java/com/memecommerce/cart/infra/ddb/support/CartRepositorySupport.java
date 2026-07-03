package com.memecommerce.cart.infra.ddb.support;

import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CartRepositorySupport {
  private CartRepositorySupport() {}

  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new CartCustomException(CartExceptionCode.CONFLICT);

    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new CartCustomException(CartExceptionCode.CONFLICT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new CartCustomException(CartExceptionCode.NOT_FOUND);
    return Map.of(CartDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}

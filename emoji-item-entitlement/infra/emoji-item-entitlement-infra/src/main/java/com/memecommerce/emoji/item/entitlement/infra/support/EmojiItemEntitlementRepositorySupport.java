package com.memecommerce.emoji.item.entitlement.infra.support;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiItemEntitlementRepositorySupport {
  private EmojiItemEntitlementRepositorySupport() {
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new IllegalArgumentException("dynamoDbClient는 필수입니다.");
    }
    return dynamoDbClient;
  }

  public static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new IllegalArgumentException("table은 필수입니다.");
    }
    return table;
  }
}

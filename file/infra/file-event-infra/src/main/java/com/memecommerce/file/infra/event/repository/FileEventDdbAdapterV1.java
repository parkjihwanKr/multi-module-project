package com.memecommerce.file.infra.event.repository;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class FileEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public FileEventDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
  }
}

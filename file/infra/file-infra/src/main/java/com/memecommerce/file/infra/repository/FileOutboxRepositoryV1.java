package com.memecommerce.file.infra.repository;

import com.memecommerce.file.port.usecase.command.CreateFileCommand;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class FileOutboxRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String outboxTable;

  public FileOutboxRepositoryV1(DynamoDbClient dynamoDbClient, String outboxTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.outboxTable = outboxTable;
  }

  public void create(CreateFileCommand command){

  }
}

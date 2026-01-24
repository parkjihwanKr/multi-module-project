package com.memecommerce.file.infra.repository;

import com.memecommerce.file.domain.outbox.FileCleanupOutbox;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import java.time.Instant;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class FileCleanupOutboxRepositoryImplV1 implements FileCleanupOutboxRepositoryV1 {

  private final DynamoDbEnhancedClient enhanced;
  private final DynamoDbTable<FileCleanupOutbox> table;

  public FileCleanupOutboxRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.enhanced = enhanced;
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(FileCleanupOutbox.class));
  }

  @Override
  public void put(FileCleanupOutbox outbox){}


  @Override
  public List<FileCleanupOutbox> listPending(int limit, Instant now){
    return null;
  }

  @Override
  public void markProcessing(String id){

  }

  @Override
  public void markDone(String id){

  }

  @Override
  public void markFailedAndBackoff(
      String id, long attempts, Instant nextRetryAt, String message){

  }
}

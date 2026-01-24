package com.memecommerce.file.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.file.infra.repository.FileCleanupOutboxRepositoryImplV1;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class FileCleanupOutboxRepositoryFactory {
  private FileCleanupOutboxRepositoryFactory() {}

  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("FILES_TABLE"))
      .orElse("memecommerce-files-cleanup-outbox");
  private static volatile FileCleanupOutboxRepositoryV1 SINGLETON;

  public static DynamoDbEnhancedClient ddb(){
    return AwsClients.ENH;
  }

  public static FileCleanupOutboxRepositoryV1 fromEnv(){
    if (SINGLETON == null) {
      synchronized (FileCleanupOutboxRepositoryFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(ddb(), ENV_TABLE);
        }
      }
    }
    return SINGLETON;
  }

  private static FileCleanupOutboxRepositoryV1 build(
      DynamoDbEnhancedClient enhanced, String tableName) {
    return new FileCleanupOutboxRepositoryImplV1(enhanced, tableName);
  }
}

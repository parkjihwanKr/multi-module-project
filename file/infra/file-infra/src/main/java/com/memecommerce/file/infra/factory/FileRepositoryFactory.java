package com.memecommerce.file.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class FileRepositoryFactory {
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("FILES_TABLE"))
      .orElse("memecommerce-files");
  private static volatile FileRepositoryV1 SINGLETON;

  public static DynamoDbEnhancedClient ddb(){
    return AwsClients.ENH;
  }
  private FileRepositoryFactory() {}

  public static FileRepositoryV1 fromEnv(){
    if (SINGLETON == null) {
      synchronized (FileRepositoryFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(ddb(), ENV_TABLE);
        }
      }
    }
    return SINGLETON;
  }

  private static FileRepositoryV1 build(
      DynamoDbEnhancedClient enhanced, String tableName) {
    return new FileRepositoryImplV1(enhanced, tableName);
  }
}

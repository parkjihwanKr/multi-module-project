package com.memecommerce.file.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.service.FileServiceImplV1;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.platform.adapters.s3.S3ObjectStorage;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

/** Infra 조립 전용 Factory: 트리거/HTTP 어디서든 호출 가능 */
public final class FileServiceFactory {
  private static final String ENV_REGION
      = Optional.ofNullable(System.getenv("AWS_REGION"))
      .orElse("ap-northeast-2");
  private static final String ENV_BUCKET
      = Optional.ofNullable(System.getenv("ROLE_FILES_BUCKET"))
      .orElse("meme-commerce-bucket");
  private static volatile FileServiceV1 SINGLETON;

  private FileServiceFactory() {}

  public static DynamoDbEnhancedClient ddb(){
    return AwsClients.ENH;
  }

  /**
   * 프로덕션/람다에서 주로 사용
   */
  public static FileServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (FileServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build( Clock.systemUTC());
        }
      }
    }
    return SINGLETON;
  }


  private static FileServiceV1 build(Clock clock) {
    FileFactory fileFactory = new FileFactory(clock);
    FileRepositoryV1 repo = FileRepositoryFactory.fromEnv();
    ObjectStoragePort storage = new S3ObjectStorage(AwsClients.s3());
    FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository
        = FileCleanupOutboxRepositoryFactory.fromEnv();
    return new FileServiceImplV1(
        fileFactory, repo, storage, ENV_BUCKET, fileCleanupOutboxRepository);
  }
}
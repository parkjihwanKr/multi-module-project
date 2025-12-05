package com.memecommerce.file.infra.factory;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.repository.FileRepositoryV1;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.infra.service.FileServiceImplV1;
import com.memecommerce.platform.adapters.s3.S3ObjectStorage;
import java.net.URI;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;

/** Infra 조립 전용 Factory: 트리거/HTTP 어디서든 호출 가능 */
public final class FileServiceFactory {

  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("FILES_TABLE"))
      .orElse("memecommerce-files");
  private static final String ENV_REGION
      = Optional.ofNullable(System.getenv("AWS_REGION"))
      .orElse("ap-northeast-2");
  private static final String ENV_BUCKET
      = Optional.ofNullable(System.getenv("ROLE_FILES_BUCKET"))
      .orElse("meme-commerce-bucket");
  private static final String ENV_ENDPOINT
      = System.getenv("DYNAMO_ENDPOINT");
  private static volatile FileServiceV1 SINGLETON;

  private FileServiceFactory() {}

  /**
   * 프로덕션/람다에서 주로 사용
   */
  public static FileServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (FileServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(defaultEnhanced(), ENV_TABLE, Clock.systemUTC());
        }
      }
    }
    return SINGLETON;
  }

  public static FileServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName) {
    return build(enhanced, tableName, Clock.systemUTC());
  }

  private static FileServiceV1 build(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {
    FileFactory fileFactory = new FileFactory(clock);
    FileRepositoryV1 repo = new FileRepositoryImplV1(enhanced, tableName);

    S3Client s3 = S3Client.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create())
        .build();
    ObjectStoragePort storage = new S3ObjectStorage(s3);

    return new FileServiceImplV1(fileFactory, repo, storage, ENV_BUCKET);
  }

  private static DynamoDbEnhancedClient defaultEnhanced() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT)); // localstack/dynamodb-local
    }

    return DynamoDbEnhancedClient.builder()
        .dynamoDbClient(ddbBuilder.build())
        .build();
  }
}
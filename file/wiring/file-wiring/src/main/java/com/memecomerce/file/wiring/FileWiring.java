package com.memecomerce.file.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.repository.FileCleanupOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.infra.service.FileOutboundPortImplV1;
import com.memecommerce.file.infra.service.FileServiceImplV1;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.platform.adapters.s3.S3ObjectStorage;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class FileWiring {
  private FileWiring() {}

  private static final String ENV_BUCKET
      = Optional.ofNullable(System.getenv("ROLE_FILES_BUCKET"))
      .orElse("meme-commerce-bucket");

  private static final String FILES_TABLE
      = Optional.ofNullable(System.getenv("FILES_TABLE"))
      .orElse("memecommerce-files");

  private static final String FILES_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("FILES_OUTBOX_TABLE"))
      .orElse("memecommerce-files-outbox");

  private static Clock clock() { return Clock.systemUTC(); }
  private static DynamoDbEnhancedClient enh() { return AwsClients.ENH; }
  private static DynamoDbClient ddb() { return AwsClients.DDB; }

  // ===== cached singletons =====
  private static volatile FileRepositoryV1 cachedFileRepository;
  private static volatile FileCleanupOutboxRepositoryV1 cachedCleanupOutboxRepository;
  private static volatile ObjectStoragePort cachedObjectStorage;

  private static volatile FileServiceV1 cachedService;
  private static volatile FileOutboundPortV1 cachedOutboundPort;
  private static volatile FileApplicationServiceV1 cachedApplicationService; // (있다면)

  // 1) repositories
  private static FileRepositoryV1 fileRepository() {
    FileRepositoryV1 local = cachedFileRepository;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedFileRepository != null) return cachedFileRepository;
      cachedFileRepository = new FileRepositoryImplV1(enh(), FILES_TABLE);
      return cachedFileRepository;
    }
  }

  private static FileCleanupOutboxRepositoryV1 cleanupOutboxRepository() {
    FileCleanupOutboxRepositoryV1 local = cachedCleanupOutboxRepository;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedCleanupOutboxRepository != null)
        return cachedCleanupOutboxRepository;
      cachedCleanupOutboxRepository
          = new FileCleanupOutboxRepositoryImplV1(ddb(), FILES_OUTBOX_TABLE);
      return cachedCleanupOutboxRepository;
    }
  }

  // 2) object storage
  private static ObjectStoragePort objectStorage() {
    ObjectStoragePort local = cachedObjectStorage;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedObjectStorage != null) return cachedObjectStorage;
      cachedObjectStorage = new S3ObjectStorage(AwsClients.s3());
      return cachedObjectStorage;
    }
  }

  // 3) domain/service
  public static FileServiceV1 fileService() {
    FileServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedService != null) return cachedService;

      FileFactory fileFactory = new FileFactory(clock());
      FileRepositoryV1 repo = fileRepository();
      ObjectStoragePort storage = objectStorage();
      FileCleanupOutboxRepositoryV1 outboxRepo = cleanupOutboxRepository();

      cachedService = new FileServiceImplV1(fileFactory, repo, storage, ENV_BUCKET, outboxRepo);
      return cachedService;
    }
  }

  // 4) outbound port (Product 쪽에서 이거 쓰고 있음)
  public static FileOutboundPortV1 useOutboundPort() {
    FileOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedOutboundPort != null) return cachedOutboundPort;

      cachedOutboundPort = new FileOutboundPortImplV1(
          new FileFactory(clock()),
          fileRepository(),
          objectStorage(),
          ENV_BUCKET,
          cleanupOutboxRepository()
      );
      return cachedOutboundPort;
    }
  }

  // 5) application service (필요 시)
  public static FileApplicationServiceV1 fileApplicationService() {
    return cachedApplicationService;
  }
}

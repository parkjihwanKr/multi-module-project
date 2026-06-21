package com.memecommerce.file.wiring;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.app.service.FileApplicationServiceImplV1;
import com.memecommerce.file.app.service.FileEventApplicationServiceImplV1;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.FileOutboundPortImplV1;
import com.memecommerce.file.infra.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileQueryRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileTxnRepositoryImplV1;
import com.memecommerce.file.infra.service.EmojiFileService;
import com.memecommerce.file.infra.service.FileOutboxProcessorServiceImplV1;
import com.memecommerce.file.infra.service.FileServiceImplV1;
import com.memecommerce.file.infra.service.MemeEmojiFileService;
import com.memecommerce.file.infra.service.PostFileService;
import com.memecommerce.file.infra.service.PresignServiceImplV1;
import com.memecommerce.file.infra.service.ProductFileService;
import com.memecommerce.file.infra.service.RoleProofFileService;
import com.memecommerce.file.infra.service.UserProfileFileService;
import com.memecommerce.file.infra.validator.FileValidator;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileQueryRepositoryV1;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.service.FileEventApplicationServiceV1;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.user.contract.client.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class FileWiring {
  private FileWiring() {}

  private static final String ENV_SSE =
      Optional.ofNullable(System.getenv("ROLE_FILES_SSE"))
          .orElse("AES256");
  private static final String PRIVATE_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME"))
          .orElse("memecommerce-private-bucket");
  private static final String PUBLIC_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME"))
          .orElse("memecommerce-public-bucket");
  private static final String FILES_TABLE =
      Optional.ofNullable(System.getenv("FILE_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("FILES_TABLE")))
          .orElse("memecommerce-files");

  private static final String FILES_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("FILES_OUTBOX_TABLE")))
          .orElse("memecommerce-file-outbox");

  private static final String FILE_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_QUEUE_URL"))
          .orElse("");

  private static Clock clock() { return PlatformClocks.utc(); }
  private static DynamoDbClient ddb() { return AwsClients.DDB; }
  private static S3Presigner presigner() { return S3Clients.presigner(); }

  private static volatile FileFactory cachedFactory;
  private static volatile FileValidator cachedFileValidator;
  private static volatile FileQueryRepositoryV1 cachedQueryRepo;
  private static volatile FileTxnRepositoryV1 cachedTxnRepo;
  private static volatile FileCleanupOutboxRepositoryV1 cachedCleanupOutboxRepo;
  private static volatile ObjectStoragePort cachedObjectStorage;

  private static volatile EmojiFileService cachedEmojiFileService;
  private static volatile MemeEmojiFileService cachedMemeEmojiFileService;
  private static volatile ProductFileService cachedProductFileService;
  private static volatile PostFileService cachedPostFileService;
  private static volatile RoleProofFileService cachedRoleProofFileService;
  private static volatile UserProfileFileService cachedUserProfileFileService;

  private static volatile FileServiceV1 cachedService;
  private static volatile PresignServiceV1 cachedPresignService;
  private static volatile FileOutboxProcessorServiceV1 cachedOutboxProcessorService;
  private static volatile FileOutboundPortV1 cachedOutboundPort;
  private static volatile FileApplicationServiceV1 cachedApplicationService;
  private static volatile FileEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile SqsEventPublisher cachedSqsPublisher;

  private static FileFactory fileFactory() {
    FileFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedFactory != null) return cachedFactory;
      cachedFactory = new FileFactory();
      return cachedFactory;
    }
  }

  private static FileValidator fileValidator() {
    FileValidator local = cachedFileValidator;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedFileValidator != null) return cachedFileValidator;
      cachedFileValidator = new FileValidator();
      return cachedFileValidator;
    }
  }

  // 1) repositories
  private static FileQueryRepositoryV1 fileQueryRepository() {
    FileQueryRepositoryV1 local = cachedQueryRepo;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedQueryRepo != null) return cachedQueryRepo;
      cachedQueryRepo = new FileQueryRepositoryImplV1(ddb(), FILES_TABLE, fileValidator());
      return cachedQueryRepo;
    }
  }

  private static FileTxnRepositoryV1 fileTxnRepository() {
    FileTxnRepositoryV1 local = cachedTxnRepo;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedTxnRepo != null) return cachedTxnRepo;
      cachedTxnRepo = new FileTxnRepositoryImplV1(ddb(), FILES_TABLE, fileValidator());
      return cachedTxnRepo;
    }
  }

  private static FileCleanupOutboxRepositoryV1 cleanupOutboxRepository() {
    FileCleanupOutboxRepositoryV1 local = cachedCleanupOutboxRepo;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedCleanupOutboxRepo != null) return cachedCleanupOutboxRepo;
      cachedCleanupOutboxRepo = new FileOutboxRepositoryImplV1(ddb(), FILES_OUTBOX_TABLE);
      return cachedCleanupOutboxRepo;
    }
  }

  // 2) object storage
  private static ObjectStoragePort objectStorage() {
    ObjectStoragePort local = cachedObjectStorage;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedObjectStorage != null) return cachedObjectStorage;
      cachedObjectStorage = new S3ObjectStorage(S3Clients.s3());
      return cachedObjectStorage;
    }
  }

  // 3) file domain services
  private static EmojiFileService emojiFileService() {
    EmojiFileService local = cachedEmojiFileService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedEmojiFileService != null) return cachedEmojiFileService;
      cachedEmojiFileService = new EmojiFileService(
          clock(),
          fileFactory(),
          fileQueryRepository(),
          fileTxnRepository(),
          objectStorage(),
          PRIVATE_BUCKET_NAME,
          cleanupOutboxRepository()
      );
      return cachedEmojiFileService;
    }
  }

  private static ProductFileService productFileService() {
    ProductFileService local = cachedProductFileService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedProductFileService != null) return cachedProductFileService;
      cachedProductFileService = new ProductFileService(
          clock(),
          fileFactory(),
          fileQueryRepository(),
          fileTxnRepository(),
          objectStorage(),
          PRIVATE_BUCKET_NAME,
          cleanupOutboxRepository()
      );
      return cachedProductFileService;
    }
  }

  private static PostFileService postFileService() {
    PostFileService local = cachedPostFileService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedPostFileService != null) return cachedPostFileService;
      cachedPostFileService = new PostFileService(
          clock(),
          fileFactory(),
          fileQueryRepository(),
          fileTxnRepository(),
          objectStorage(),
          PUBLIC_BUCKET_NAME,
          cleanupOutboxRepository()
      );
      return cachedPostFileService;
    }
  }

  private static MemeEmojiFileService memeEmojiFileService() {
    MemeEmojiFileService local = cachedMemeEmojiFileService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedMemeEmojiFileService != null) return cachedMemeEmojiFileService;
      cachedMemeEmojiFileService = new MemeEmojiFileService(
          clock(),
          fileFactory(),
          fileQueryRepository(),
          fileTxnRepository(),
          objectStorage(),
          PUBLIC_BUCKET_NAME
      );
      return cachedMemeEmojiFileService;
    }
  }

  private static RoleProofFileService roleProofFileService() {
    RoleProofFileService local = cachedRoleProofFileService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedRoleProofFileService != null) return cachedRoleProofFileService;
      cachedRoleProofFileService = new RoleProofFileService(
          clock(),
          fileFactory(),
          fileQueryRepository(),
          fileTxnRepository(),
          objectStorage(),
          PRIVATE_BUCKET_NAME
      );
      return cachedRoleProofFileService;
    }
  }

  private static UserProfileFileService userProfileFileService() {
    UserProfileFileService local = cachedUserProfileFileService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedUserProfileFileService != null) return cachedUserProfileFileService;
      cachedUserProfileFileService =
          new UserProfileFileService(fileQueryRepository(), fileTxnRepository());
      return cachedUserProfileFileService;
    }
  }

  // 4) application/service
  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedSqsPublisher != null) return cachedSqsPublisher;
      cachedSqsPublisher = new SqsEventPublisher(JsonMapperFactory.defaultMapper());
      return cachedSqsPublisher;
    }
  }

  public static FileServiceV1 fileService() {
    FileServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedService != null) return cachedService;
      cachedService = new FileServiceImplV1(
          clock(),
          fileQueryRepository(),
          fileTxnRepository(),
          objectStorage(),
          PRIVATE_BUCKET_NAME);
      return cachedService;
    }
  }

  public static PresignServiceV1 presignService() {
    PresignServiceV1 local = cachedPresignService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedPresignService != null) return cachedPresignService;
      cachedPresignService = new PresignServiceImplV1(
          presigner(),
          ENV_SSE,
          PRIVATE_BUCKET_NAME,
          PUBLIC_BUCKET_NAME);
      return cachedPresignService;
    }
  }

  public static FileOutboxProcessorServiceV1 fileOutboxProcessorService() {
    FileOutboxProcessorServiceV1 local = cachedOutboxProcessorService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedOutboxProcessorService != null) return cachedOutboxProcessorService;
      cachedOutboxProcessorService = new FileOutboxProcessorServiceImplV1(
          cleanupOutboxRepository(),
          fileService(),
          sqsEventPublisher(),
          requireNonBlank("FILE_OUTBOX_QUEUE_URL", FILE_OUTBOX_QUEUE_URL));
      return cachedOutboxProcessorService;
    }
  }

  public static FileOutboundPortV1 useOutboundPort() {
    FileOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedOutboundPort != null) return cachedOutboundPort;

      cachedOutboundPort = new FileOutboundPortImplV1(
          productFileService(),
          emojiFileService(),
          memeEmojiFileService(),
          roleProofFileService(),
          userProfileFileService(),
          postFileService()
      );
      return cachedOutboundPort;
    }
  }

  public static FileEventApplicationServiceV1 fileEventApplicationService() {
    FileEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedEventApplicationService != null) return cachedEventApplicationService;

      cachedEventApplicationService =
          new FileEventApplicationServiceImplV1(fileOutboxProcessorService());
      return cachedEventApplicationService;
    }
  }

  public static FileApplicationServiceV1 fileApplicationService(
      UserQueryOutboundPortV1 userOutboundPort
  ) {
    FileApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new FileApplicationServiceImplV1(
          userOutboundPort,
          presignService());
      return cachedApplicationService;
    }
  }
}

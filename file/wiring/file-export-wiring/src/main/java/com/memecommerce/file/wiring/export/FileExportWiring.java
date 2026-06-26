package com.memecommerce.file.wiring.export;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.service.EmojiFileService;
import com.memecommerce.file.infra.export.service.FileOutboundPortImplV1;
import com.memecommerce.file.infra.export.service.MemeEmojiFileService;
import com.memecommerce.file.infra.export.service.PostFileService;
import com.memecommerce.file.infra.export.service.ProductFileService;
import com.memecommerce.file.infra.export.service.RoleProofFileService;
import com.memecommerce.file.infra.export.service.UserProfileFileService;
import com.memecommerce.file.infra.export.validator.EmojiFileCommandValidator;
import com.memecommerce.file.infra.export.validator.FileCommandValidatorSupport;
import com.memecommerce.file.infra.export.validator.FileOutboundAdapterValidator;
import com.memecommerce.file.infra.export.validator.MemeEmojiFileCommandValidator;
import com.memecommerce.file.infra.export.validator.PostFileCommandValidator;
import com.memecommerce.file.infra.export.validator.ProductFileCommandValidator;
import com.memecommerce.file.infra.export.validator.RoleProofFileCommandValidator;
import com.memecommerce.file.infra.export.validator.UserProfileFileCommandValidator;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public class FileExportWiring {
  private FileExportWiring() {}
  private static final String FILE_TABLE_NAME =
      System.getenv().getOrDefault("FILE_TABLE_NAME", "memeowhub-files");

  private static final String FILE_OUTBOX_TABLE_NAME =
      System.getenv().getOrDefault("FILE_OUTBOX_TABLE_NAME", "memeowhub-file-outbox");

  private static final String PRIVATE_BUCKET_NAME =
      System.getenv().getOrDefault("PRIVATE_BUCKET_NAME", "memeowhub-private-bucket");

  private static final String PUBLIC_BUCKET_NAME =
      System.getenv().getOrDefault("PUBLIC_BUCKET_NAME", "memeowhub-public-bucket");
  private static final Clock UTC_CLOCK = Clock.systemUTC();


  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddb() {
    return AwsClients.DDB;
  }

  private static S3Presigner presigner() {
    return S3Clients.presigner();
  }

  private static volatile ObjectStoragePort cachedObjectStorage;
  private static volatile FileOutboundPortV1 cachedOutboundPort;

  private static volatile FileFactory cachedFileFactory;
  private static volatile FileDdbOutboundAdapterImplV1 cachedFileDdbOutboundAdapter;
  private static volatile FileOutboxRepositoryImplV1 cachedCleanupOutboxRepository;

  private static volatile FileCommandValidatorSupport cachedFileCommandValidatorSupport;
  private static volatile FileOutboundAdapterValidator cachedFileOutboundAdapterValidator;

  private static volatile EmojiFileCommandValidator cachedEmojiFileCommandValidator;
  private static volatile MemeEmojiFileCommandValidator cachedMemeEmojiFileCommandValidator;
  private static volatile ProductFileCommandValidator cachedProductFileCommandValidator;
  private static volatile PostFileCommandValidator cachedPostFileCommandValidator;
  private static volatile RoleProofFileCommandValidator cachedRoleProofFileCommandValidator;
  private static volatile UserProfileFileCommandValidator cachedUserProfileFileCommandValidator;

  private static volatile EmojiFileService cachedEmojiFileService;
  private static volatile MemeEmojiFileService cachedMemeEmojiFileService;
  private static volatile ProductFileService cachedProductFileService;
  private static volatile PostFileService cachedPostFileService;
  private static volatile RoleProofFileService cachedRoleProofFileService;
  private static volatile UserProfileFileService cachedUserProfileFileService;

  public static FileOutboundPortV1 outboundPort() {
    FileOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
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

  private static ObjectStoragePort objectStorage() {
    ObjectStoragePort local = cachedObjectStorage;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedObjectStorage != null) return cachedObjectStorage;

      cachedObjectStorage = new S3ObjectStorage(S3Clients.s3());
      return cachedObjectStorage;
    }
  }

  private static FileFactory fileFactory() {
    FileFactory local = cachedFileFactory;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedFileFactory != null) return cachedFileFactory;

      cachedFileFactory = new FileFactory();
      return cachedFileFactory;
    }
  }

  private static FileDdbOutboundAdapterImplV1 fileDdbOutboundAdapter() {
    FileDdbOutboundAdapterImplV1 local = cachedFileDdbOutboundAdapter;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedFileDdbOutboundAdapter != null) return cachedFileDdbOutboundAdapter;

      cachedFileDdbOutboundAdapter = new FileDdbOutboundAdapterImplV1(
          ddb(),
          FILE_TABLE_NAME,
          fileOutboundAdapterValidator()
      );

      return cachedFileDdbOutboundAdapter;
    }
  }

  private static FileOutboxRepositoryImplV1 cleanupOutboxRepository() {
    FileOutboxRepositoryImplV1 local = cachedCleanupOutboxRepository;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedCleanupOutboxRepository != null) return cachedCleanupOutboxRepository;

      cachedCleanupOutboxRepository = new FileOutboxRepositoryImplV1(
          ddb(),
          FILE_OUTBOX_TABLE_NAME
      );

      return cachedCleanupOutboxRepository;
    }
  }

  private static FileCommandValidatorSupport fileCommandValidatorSupport() {
    FileCommandValidatorSupport local = cachedFileCommandValidatorSupport;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedFileCommandValidatorSupport != null) return cachedFileCommandValidatorSupport;

      cachedFileCommandValidatorSupport = new FileCommandValidatorSupport();
      return cachedFileCommandValidatorSupport;
    }
  }

  private static FileOutboundAdapterValidator fileOutboundAdapterValidator() {
    FileOutboundAdapterValidator local = cachedFileOutboundAdapterValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedFileOutboundAdapterValidator != null) return cachedFileOutboundAdapterValidator;

      cachedFileOutboundAdapterValidator = new FileOutboundAdapterValidator();
      return cachedFileOutboundAdapterValidator;
    }
  }

  private static EmojiFileCommandValidator emojiFileCommandValidator() {
    EmojiFileCommandValidator local = cachedEmojiFileCommandValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedEmojiFileCommandValidator != null) return cachedEmojiFileCommandValidator;

      cachedEmojiFileCommandValidator =
          new EmojiFileCommandValidator(fileCommandValidatorSupport());

      return cachedEmojiFileCommandValidator;
    }
  }

  private static MemeEmojiFileCommandValidator memeEmojiFileCommandValidator() {
    MemeEmojiFileCommandValidator local = cachedMemeEmojiFileCommandValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedMemeEmojiFileCommandValidator != null) {
        return cachedMemeEmojiFileCommandValidator;
      }

      cachedMemeEmojiFileCommandValidator =
          new MemeEmojiFileCommandValidator(fileCommandValidatorSupport());

      return cachedMemeEmojiFileCommandValidator;
    }
  }

  private static ProductFileCommandValidator productFileCommandValidator() {
    ProductFileCommandValidator local = cachedProductFileCommandValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedProductFileCommandValidator != null) {
        return cachedProductFileCommandValidator;
      }

      cachedProductFileCommandValidator =
          new ProductFileCommandValidator(fileCommandValidatorSupport());

      return cachedProductFileCommandValidator;
    }
  }

  private static PostFileCommandValidator postFileCommandValidator() {
    PostFileCommandValidator local = cachedPostFileCommandValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedPostFileCommandValidator != null) return cachedPostFileCommandValidator;

      cachedPostFileCommandValidator =
          new PostFileCommandValidator(fileCommandValidatorSupport());

      return cachedPostFileCommandValidator;
    }
  }

  private static RoleProofFileCommandValidator roleProofFileCommandValidator() {
    RoleProofFileCommandValidator local = cachedRoleProofFileCommandValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedRoleProofFileCommandValidator != null) {
        return cachedRoleProofFileCommandValidator;
      }

      cachedRoleProofFileCommandValidator =
          new RoleProofFileCommandValidator(fileCommandValidatorSupport());

      return cachedRoleProofFileCommandValidator;
    }
  }

  private static UserProfileFileCommandValidator userProfileFileCommandValidator() {
    UserProfileFileCommandValidator local = cachedUserProfileFileCommandValidator;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedUserProfileFileCommandValidator != null) {
        return cachedUserProfileFileCommandValidator;
      }

      cachedUserProfileFileCommandValidator =
          new UserProfileFileCommandValidator(fileCommandValidatorSupport());

      return cachedUserProfileFileCommandValidator;
    }
  }

  private static EmojiFileService emojiFileService() {
    EmojiFileService local = cachedEmojiFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedEmojiFileService != null) return cachedEmojiFileService;

      cachedEmojiFileService = new EmojiFileService(
          emojiFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(),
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

    synchronized (FileExportWiring.class) {
      if (cachedProductFileService != null) return cachedProductFileService;

      cachedProductFileService = new ProductFileService(
          productFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(),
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

    synchronized (FileExportWiring.class) {
      if (cachedPostFileService != null) return cachedPostFileService;

      cachedPostFileService = new PostFileService(
          postFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(),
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

    synchronized (FileExportWiring.class) {
      if (cachedMemeEmojiFileService != null) return cachedMemeEmojiFileService;

      cachedMemeEmojiFileService = new MemeEmojiFileService(
          memeEmojiFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(),
          objectStorage(),
          PUBLIC_BUCKET_NAME
      );

      return cachedMemeEmojiFileService;
    }
  }

  private static RoleProofFileService roleProofFileService() {
    RoleProofFileService local = cachedRoleProofFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedRoleProofFileService != null) return cachedRoleProofFileService;

      cachedRoleProofFileService = new RoleProofFileService(
          roleProofFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(),
          objectStorage(),
          PRIVATE_BUCKET_NAME
      );

      return cachedRoleProofFileService;
    }
  }

  private static UserProfileFileService userProfileFileService() {
    UserProfileFileService local = cachedUserProfileFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedUserProfileFileService != null) return cachedUserProfileFileService;

      cachedUserProfileFileService = new UserProfileFileService(
          userProfileFileCommandValidator(),
          fileDdbOutboundAdapter()
      );

      return cachedUserProfileFileService;
    }
  }
}
package com.memecommerce.file.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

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
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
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

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static Clock clock() {
    return UTC_CLOCK;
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
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedOutboundPort = new FileOutboundPortImplV1(
          productFileService(dynamoDbClient),
          emojiFileService(dynamoDbClient),
          memeEmojiFileService(dynamoDbClient),
          roleProofFileService(dynamoDbClient),
          userProfileFileService(dynamoDbClient),
          postFileService(dynamoDbClient)
      );

      return cachedOutboundPort;
    }
  }

  public static FileOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new FileOutboundPortImplV1(
          productFileService(dynamoDbClient),
          emojiFileService(dynamoDbClient),
          memeEmojiFileService(dynamoDbClient),
          roleProofFileService(dynamoDbClient),
          userProfileFileService(dynamoDbClient),
          postFileService(dynamoDbClient)
      );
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

  private static FileDdbOutboundAdapterImplV1 fileDdbOutboundAdapter(DynamoDbClient dynamoDbClient) {
    FileDdbOutboundAdapterImplV1 local = cachedFileDdbOutboundAdapter;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedFileDdbOutboundAdapter != null) return cachedFileDdbOutboundAdapter;

      cachedFileDdbOutboundAdapter = new FileDdbOutboundAdapterImplV1(
          dynamoDbClient,
          FILE_TABLE_NAME,
          fileOutboundAdapterValidator()
      );

      return cachedFileDdbOutboundAdapter;
    }
  }

  private static FileOutboxRepositoryImplV1 cleanupOutboxRepository(DynamoDbClient dynamoDbClient) {
    FileOutboxRepositoryImplV1 local = cachedCleanupOutboxRepository;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedCleanupOutboxRepository != null) return cachedCleanupOutboxRepository;

      cachedCleanupOutboxRepository = new FileOutboxRepositoryImplV1(
          dynamoDbClient,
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

  private static EmojiFileService emojiFileService(DynamoDbClient dynamoDbClient) {
    EmojiFileService local = cachedEmojiFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedEmojiFileService != null) return cachedEmojiFileService;

      cachedEmojiFileService = new EmojiFileService(
          emojiFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(dynamoDbClient),
          objectStorage(),
          PRIVATE_BUCKET_NAME,
          cleanupOutboxRepository(dynamoDbClient)
      );

      return cachedEmojiFileService;
    }
  }

  private static ProductFileService productFileService(DynamoDbClient dynamoDbClient) {
    ProductFileService local = cachedProductFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedProductFileService != null) return cachedProductFileService;

      cachedProductFileService = new ProductFileService(
          productFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(dynamoDbClient),
          objectStorage(),
          PRIVATE_BUCKET_NAME,
          PUBLIC_BUCKET_NAME,
          cleanupOutboxRepository(dynamoDbClient)
      );

      return cachedProductFileService;
    }
  }

  private static PostFileService postFileService(DynamoDbClient dynamoDbClient) {
    PostFileService local = cachedPostFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedPostFileService != null) return cachedPostFileService;

      cachedPostFileService = new PostFileService(
          postFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(dynamoDbClient),
          objectStorage(),
          PUBLIC_BUCKET_NAME,
          cleanupOutboxRepository(dynamoDbClient)
      );

      return cachedPostFileService;
    }
  }

  private static MemeEmojiFileService memeEmojiFileService(DynamoDbClient dynamoDbClient) {
    MemeEmojiFileService local = cachedMemeEmojiFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedMemeEmojiFileService != null) return cachedMemeEmojiFileService;

      cachedMemeEmojiFileService = new MemeEmojiFileService(
          memeEmojiFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(dynamoDbClient),
          objectStorage(),
          PUBLIC_BUCKET_NAME
      );

      return cachedMemeEmojiFileService;
    }
  }

  private static RoleProofFileService roleProofFileService(DynamoDbClient dynamoDbClient) {
    RoleProofFileService local = cachedRoleProofFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedRoleProofFileService != null) return cachedRoleProofFileService;

      cachedRoleProofFileService = new RoleProofFileService(
          roleProofFileCommandValidator(),
          clock(),
          fileFactory(),
          fileDdbOutboundAdapter(dynamoDbClient),
          objectStorage(),
          PRIVATE_BUCKET_NAME
      );

      return cachedRoleProofFileService;
    }
  }

  private static UserProfileFileService userProfileFileService(DynamoDbClient dynamoDbClient) {
    UserProfileFileService local = cachedUserProfileFileService;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedUserProfileFileService != null) return cachedUserProfileFileService;

      cachedUserProfileFileService = new UserProfileFileService(
          userProfileFileCommandValidator(),
          fileDdbOutboundAdapter(dynamoDbClient)
      );

      return cachedUserProfileFileService;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) return local;

    synchronized (FileExportWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }
}

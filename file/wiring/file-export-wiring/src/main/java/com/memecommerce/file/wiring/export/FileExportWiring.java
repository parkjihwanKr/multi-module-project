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
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public class FileExportWiring {
  private FileExportWiring() {}

  private static final String FILE_TABLE_NAME =
      System.getenv().getOrDefault("FILE_TABLE_NAME", "memeowhub-files");

  private static final String FILE_OUTBOX_TABLE_NAME =
      System.getenv().getOrDefault("FILE_OUTBOX_TABLE_NAME", "memeowhub-file-outbox");

  private static final String PRIVATE_BUCKET =
      System.getenv().getOrDefault("PRIVATE_BUCKET_NAME", "memeowhub-private-bucket");

  private static final String PUBLIC_BUCKET =
      System.getenv().getOrDefault("PUBLIC_BUCKET_NAME", "memeowhub-public-bucket");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(FileExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static S3Presigner presigner() {
    return S3Clients.presigner();
  }

  private static final LazyWiring<ObjectStoragePort> cachedObjectStorage =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<FileOutboundPortV1> cachedOutboundPort =
      new LazyWiring<>(FileExportWiring.class);

  private static final LazyWiring<FileFactory> cachedFileFactory =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<FileDdbOutboundAdapterImplV1> cachedFileDdbOutboundAdapter =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<FileOutboxRepositoryImplV1> cachedCleanupOutboxRepository =
      new LazyWiring<>(FileExportWiring.class);

  private static final LazyWiring<FileCommandValidatorSupport> cachedFileCommandValidatorSupport =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<FileOutboundAdapterValidator> cachedFileOutboundAdapterValidator =
      new LazyWiring<>(FileExportWiring.class);

  private static final LazyWiring<EmojiFileCommandValidator> cachedEmojiFileCommandValidator =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<MemeEmojiFileCommandValidator>
      cachedMemeEmojiFileCommandValidator = new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<ProductFileCommandValidator> cachedProductFileCommandValidator =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<PostFileCommandValidator> cachedPostFileCommandValidator =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<RoleProofFileCommandValidator>
      cachedRoleProofFileCommandValidator = new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<UserProfileFileCommandValidator>
      cachedUserProfileFileCommandValidator = new LazyWiring<>(FileExportWiring.class);

  private static final LazyWiring<EmojiFileService> cachedEmojiFileService =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<MemeEmojiFileService> cachedMemeEmojiFileService =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<ProductFileService> cachedProductFileService =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<PostFileService> cachedPostFileService =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<RoleProofFileService> cachedRoleProofFileService =
      new LazyWiring<>(FileExportWiring.class);
  private static final LazyWiring<UserProfileFileService> cachedUserProfileFileService =
      new LazyWiring<>(FileExportWiring.class);

  public static FileOutboundPortV1 outboundPort() {
    return cachedOutboundPort.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new FileOutboundPortImplV1(
              productFileService(dynamoDbClient),
              emojiFileService(dynamoDbClient),
              memeEmojiFileService(dynamoDbClient),
              roleProofFileService(dynamoDbClient),
              userProfileFileService(dynamoDbClient),
              postFileService(dynamoDbClient));
        });
  }

  public static FileOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new FileOutboundPortImplV1(
        productFileService(dynamoDbClient),
        emojiFileService(dynamoDbClient),
        memeEmojiFileService(dynamoDbClient),
        roleProofFileService(dynamoDbClient),
        userProfileFileService(dynamoDbClient),
        postFileService(dynamoDbClient));
  }

  private static ObjectStoragePort objectStorage() {
    return cachedObjectStorage.get(() -> new S3ObjectStorage(S3Clients.s3()));
  }

  private static FileFactory fileFactory() {
    return cachedFileFactory.get(() -> new FileFactory());
  }

  private static FileDdbOutboundAdapterImplV1 fileDdbOutboundAdapter(
      DynamoDbClient dynamoDbClient) {
    return cachedFileDdbOutboundAdapter.get(
        () ->
            new FileDdbOutboundAdapterImplV1(
                dynamoDbClient, FILE_TABLE_NAME, fileOutboundAdapterValidator()));
  }

  private static FileOutboxRepositoryImplV1 cleanupOutboxRepository(DynamoDbClient dynamoDbClient) {
    return cachedCleanupOutboxRepository.get(
        () -> new FileOutboxRepositoryImplV1(dynamoDbClient, FILE_OUTBOX_TABLE_NAME));
  }

  private static FileCommandValidatorSupport fileCommandValidatorSupport() {
    return cachedFileCommandValidatorSupport.get(() -> new FileCommandValidatorSupport());
  }

  private static FileOutboundAdapterValidator fileOutboundAdapterValidator() {
    return cachedFileOutboundAdapterValidator.get(() -> new FileOutboundAdapterValidator());
  }

  private static EmojiFileCommandValidator emojiFileCommandValidator() {
    return cachedEmojiFileCommandValidator.get(
        () -> new EmojiFileCommandValidator(fileCommandValidatorSupport()));
  }

  private static MemeEmojiFileCommandValidator memeEmojiFileCommandValidator() {
    return cachedMemeEmojiFileCommandValidator.get(
        () -> new MemeEmojiFileCommandValidator(fileCommandValidatorSupport()));
  }

  private static ProductFileCommandValidator productFileCommandValidator() {
    return cachedProductFileCommandValidator.get(
        () -> new ProductFileCommandValidator(fileCommandValidatorSupport()));
  }

  private static PostFileCommandValidator postFileCommandValidator() {
    return cachedPostFileCommandValidator.get(
        () -> new PostFileCommandValidator(fileCommandValidatorSupport()));
  }

  private static RoleProofFileCommandValidator roleProofFileCommandValidator() {
    return cachedRoleProofFileCommandValidator.get(
        () -> new RoleProofFileCommandValidator(fileCommandValidatorSupport()));
  }

  private static UserProfileFileCommandValidator userProfileFileCommandValidator() {
    return cachedUserProfileFileCommandValidator.get(
        () -> new UserProfileFileCommandValidator(fileCommandValidatorSupport()));
  }

  private static EmojiFileService emojiFileService(DynamoDbClient dynamoDbClient) {
    return cachedEmojiFileService.get(
        () ->
            new EmojiFileService(
                emojiFileCommandValidator(),
                clock(),
                fileFactory(),
                fileDdbOutboundAdapter(dynamoDbClient),
                objectStorage(),
                PUBLIC_BUCKET,
                cleanupOutboxRepository(dynamoDbClient)));
  }

  private static ProductFileService productFileService(DynamoDbClient dynamoDbClient) {
    return cachedProductFileService.get(
        () ->
            new ProductFileService(
                productFileCommandValidator(),
                clock(),
                fileFactory(),
                fileDdbOutboundAdapter(dynamoDbClient),
                objectStorage(),
                PRIVATE_BUCKET,
                PUBLIC_BUCKET,
                cleanupOutboxRepository(dynamoDbClient)));
  }

  private static PostFileService postFileService(DynamoDbClient dynamoDbClient) {
    return cachedPostFileService.get(
        () ->
            new PostFileService(
                postFileCommandValidator(),
                clock(),
                fileFactory(),
                fileDdbOutboundAdapter(dynamoDbClient),
                objectStorage(),
                PUBLIC_BUCKET,
                cleanupOutboxRepository(dynamoDbClient)));
  }

  private static MemeEmojiFileService memeEmojiFileService(DynamoDbClient dynamoDbClient) {
    return cachedMemeEmojiFileService.get(
        () ->
            new MemeEmojiFileService(
                memeEmojiFileCommandValidator(),
                clock(),
                fileFactory(),
                fileDdbOutboundAdapter(dynamoDbClient),
                objectStorage(),
                PUBLIC_BUCKET));
  }

  private static RoleProofFileService roleProofFileService(DynamoDbClient dynamoDbClient) {
    return cachedRoleProofFileService.get(
        () ->
            new RoleProofFileService(
                roleProofFileCommandValidator(),
                clock(),
                fileFactory(),
                fileDdbOutboundAdapter(dynamoDbClient),
                objectStorage(),
                PRIVATE_BUCKET));
  }

  private static UserProfileFileService userProfileFileService(DynamoDbClient dynamoDbClient) {
    return cachedUserProfileFileService.get(
        () ->
            new UserProfileFileService(
                userProfileFileCommandValidator(), fileDdbOutboundAdapter(dynamoDbClient)));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    return cachedDdbHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build());
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }
}

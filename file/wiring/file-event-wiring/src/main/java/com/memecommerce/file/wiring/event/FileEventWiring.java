package com.memecommerce.file.wiring.event;

import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.file.app.event.FileEventApplicationServiceImplV1;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.infra.event.role.RoleProofFileEventDdbAdapter;
import com.memecommerce.file.infra.event.role.RoleProofFileEventService;
import com.memecommerce.file.infra.event.service.EmojiFileEventServiceImplV1;
import com.memecommerce.file.infra.event.service.FileOutboxProcessorServiceImplV1;
import com.memecommerce.file.infra.event.service.MemeEmojiFileEventServiceImplV1;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.infra.validator.FileValidator;
import com.memecommerce.file.port.event.service.EmojiFileEventServiceV1;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.service.MemeEmojiFileEventServiceV1;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.notification.wiring.NotificationWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class FileEventWiring {

  private FileEventWiring() {}

  private static final String FILE_TABLE_NAME =
      Optional.ofNullable(System.getenv("FILE_TABLE_NAME")).orElse("memeowhub-files");

  private static final String FILE_OUTBOX_TABLE_NAME =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_TABLE_NAME")).orElse("memeowhub-file-outbox");

  private static final String FILE_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_QUEUE_URL")).orElse("");
  private static final String PRIVATE_BUCKET =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME")).orElse("");
  private static final String PUBLIC_BUCKET =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME")).orElse("");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static final LazyWiring<SqsEventPublisher> cachedSqsPublisher =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<S3ObjectStorage> cachedObjectStorage =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileFactory> cachedFileFactory =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileValidator> cachedFileValidator =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileRepositoryImplV1> cachedFileRepository =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileOutboxRepositoryImplV1> cachedOutboxRepository =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileEventAdapterV1> cachedFileEventAdapter =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileOutboxProcessorServiceV1> cachedOutboxProcessorService =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileOutboxWorkflowPayloadConverter>
      cachedWorkflowPayloadConverter = new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<FileEventApplicationServiceV1> cachedFileEventApplicationService =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<EmojiFileEventServiceV1> cachedEmojiFileEventService =
      new LazyWiring<>(FileEventWiring.class);
  private static final LazyWiring<MemeEmojiFileEventServiceV1> cachedMemeEmojiFileEventService =
      new LazyWiring<>(FileEventWiring.class);

  private static DynamoDbClient ddb() {
    return AwsDdbClients.ddbClient();
  }

  private static SqsEventPublisher sqsEventPublisher() {
    return cachedSqsPublisher.get(() -> new SqsEventPublisher(JsonMapperFactory.defaultMapper()));
  }

  private static S3ObjectStorage objectStorage() {
    return cachedObjectStorage.get(() -> new S3ObjectStorage(S3Clients.s3()));
  }

  private static FileFactory fileFactory() {
    return cachedFileFactory.get(() -> new FileFactory());
  }

  private static FileValidator fileValidator() {
    return cachedFileValidator.get(() -> new FileValidator());
  }

  private static FileRepositoryImplV1 fileRepository(DynamoDbClient dynamoDbClient) {
    return cachedFileRepository.get(
        () -> new FileRepositoryImplV1(dynamoDbClient, FILE_TABLE_NAME, fileValidator()));
  }

  private static FileOutboxRepositoryImplV1 outboxRepository(DynamoDbClient dynamoDbClient) {
    return cachedOutboxRepository.get(
        () -> new FileOutboxRepositoryImplV1(dynamoDbClient, FILE_OUTBOX_TABLE_NAME));
  }

  public static FileOutboxProcessorServiceV1 fileOutboxProcessorService() {
    return cachedOutboxProcessorService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddb();
          return new FileOutboxProcessorServiceImplV1(
              fileEventAdapter(dynamoDbClient),
              sqsEventPublisher(),
              requireNonBlank("FILE_OUTBOX_QUEUE_URL", FILE_OUTBOX_QUEUE_URL),
              objectStorage(),
              requireNonBlank("PRIVATE_BUCKET_NAME", PRIVATE_BUCKET),
              requireNonBlank("PUBLIC_BUCKET_NAME", PUBLIC_BUCKET),
              new RoleProofFileEventService(
                  new RoleProofFileEventDdbAdapter(dynamoDbClient, FILE_TABLE_NAME),
                  objectStorage(),
                  requireNonBlank("PRIVATE_BUCKET_NAME", PRIVATE_BUCKET),
                  clock(),
                  fileFactory()));
        });
  }

  public static FileEventApplicationServiceV1 fileEventApplicationService() {
    return cachedFileEventApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddb();
          return new FileEventApplicationServiceImplV1(
              fileOutboxProcessorService(),
              workflowPayloadConverter(),
              () -> ProductExportWiring.commandOutboundPort(dynamoDbClient),
              () -> NotificationWiring.commandOutboundPort(dynamoDbClient),
              () -> UserExportWiring.useOutboundPort(dynamoDbClient),
              () -> EmojiExportWiring.commandOutboundPort(dynamoDbClient),
              () -> emojiFileEventService(dynamoDbClient),
              () -> MemeEmojiExportWiring.commandOutboundPort(dynamoDbClient),
              () -> memeEmojiFileEventService(dynamoDbClient),
              () -> PromotionExportWiring.commandOutboundPort(dynamoDbClient),
              () ->
                  com.memecommerce.inventory.wiring.export.InventoryExportWiring
                      .commandOutboundPort(dynamoDbClient));
        });
  }

  public static EmojiFileEventServiceV1 emojiFileEventService(DynamoDbClient dynamoDbClient) {
    return cachedEmojiFileEventService.get(
        () ->
            new EmojiFileEventServiceImplV1(
                fileEventAdapter(dynamoDbClient),
                requireNonBlank("PUBLIC_BUCKET_NAME", PUBLIC_BUCKET),
                clock(),
                fileFactory()));
  }

  private static FileEventAdapterV1 fileEventAdapter(DynamoDbClient dynamoDbClient) {
    return cachedFileEventAdapter.get(
        () ->
            new FileEventAdapterV1(
                dynamoDbClient,
                FILE_TABLE_NAME,
                fileRepository(dynamoDbClient),
                outboxRepository(dynamoDbClient)));
  }

  public static MemeEmojiFileEventServiceV1 memeEmojiFileEventService(
      DynamoDbClient dynamoDbClient) {
    return cachedMemeEmojiFileEventService.get(
        () ->
            new MemeEmojiFileEventServiceImplV1(
                fileEventAdapter(dynamoDbClient),
                requireNonBlank("PUBLIC_BUCKET_NAME", PUBLIC_BUCKET),
                clock(),
                fileFactory()));
  }

  private static FileOutboxWorkflowPayloadConverter workflowPayloadConverter() {
    return cachedWorkflowPayloadConverter.get(
        () -> new FileOutboxWorkflowPayloadConverter(JsonMapperFactory.defaultMapper(), clock()));
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

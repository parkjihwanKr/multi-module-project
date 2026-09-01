package com.memecommerce.file.wiring.event;

import com.memecommerce.file.app.event.FileEventApplicationServiceImplV1;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.infra.event.service.FileOutboxProcessorServiceImplV1;
import com.memecommerce.file.infra.event.role.RoleProofFileEventDdbAdapter;
import com.memecommerce.file.infra.event.role.RoleProofFileEventService;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.infra.validator.FileValidator;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.service.EmojiFileEventServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.event.service.EmojiFileEventServiceImplV1;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class FileEventWiring {

  private FileEventWiring() {}

  private static final String FILE_TABLE_NAME =
      Optional.ofNullable(System.getenv("FILE_TABLE_NAME"))
          .orElse("memeowhub-files");

  private static final String FILE_OUTBOX_TABLE_NAME =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_TABLE_NAME"))
          .orElse("memeowhub-file-outbox");

  private static final String FILE_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_QUEUE_URL"))
          .orElse("");
  private static final String PRIVATE_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME")).orElse("");
  private static final String PUBLIC_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME")).orElse("");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile FileValidator cachedFileValidator;
  private static volatile FileRepositoryImplV1 cachedFileRepository;
  private static volatile FileOutboxRepositoryImplV1 cachedOutboxRepository;
  private static volatile FileOutboxProcessorServiceV1 cachedOutboxProcessorService;
  private static volatile FileOutboxWorkflowPayloadConverter cachedWorkflowPayloadConverter;
  private static volatile FileEventApplicationServiceV1 cachedFileEventApplicationService;
  private static volatile EmojiFileEventServiceV1 cachedEmojiFileEventService;

  private static DynamoDbClient ddb() {
    return AwsDdbClients.ddbClient();
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedSqsPublisher != null) return cachedSqsPublisher;

      cachedSqsPublisher = new SqsEventPublisher(JsonMapperFactory.defaultMapper());
      return cachedSqsPublisher;
    }
  }

  private static FileValidator fileValidator() {
    FileValidator local = cachedFileValidator;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedFileValidator != null) return cachedFileValidator;

      cachedFileValidator = new FileValidator();
      return cachedFileValidator;
    }
  }

  private static FileRepositoryImplV1 fileRepository(DynamoDbClient dynamoDbClient) {
    FileRepositoryImplV1 local = cachedFileRepository;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedFileRepository != null) return cachedFileRepository;

      cachedFileRepository = new FileRepositoryImplV1(
          dynamoDbClient,
          FILE_TABLE_NAME,
          fileValidator());

      return cachedFileRepository;
    }
  }

  private static FileOutboxRepositoryImplV1 outboxRepository(DynamoDbClient dynamoDbClient) {
    FileOutboxRepositoryImplV1 local = cachedOutboxRepository;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedOutboxRepository != null) return cachedOutboxRepository;

      cachedOutboxRepository = new FileOutboxRepositoryImplV1(
          dynamoDbClient,
          FILE_OUTBOX_TABLE_NAME);

      return cachedOutboxRepository;
    }
  }

  public static FileOutboxProcessorServiceV1 fileOutboxProcessorService() {
    FileOutboxProcessorServiceV1 local = cachedOutboxProcessorService;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedOutboxProcessorService != null) return cachedOutboxProcessorService;
      DynamoDbClient dynamoDbClient = ddb();
      cachedOutboxProcessorService = new FileOutboxProcessorServiceImplV1(
          outboxRepository(dynamoDbClient),
          fileRepository(dynamoDbClient),
          sqsEventPublisher(),
          requireNonBlank("FILE_OUTBOX_QUEUE_URL", FILE_OUTBOX_QUEUE_URL),
          new S3ObjectStorage(S3Clients.s3()),
          requireNonBlank("PRIVATE_BUCKET_NAME", PRIVATE_BUCKET_NAME),
          requireNonBlank("PUBLIC_BUCKET_NAME", PUBLIC_BUCKET_NAME),
          new RoleProofFileEventService(
              new RoleProofFileEventDdbAdapter(dynamoDbClient, FILE_TABLE_NAME),
              new S3ObjectStorage(S3Clients.s3()),
              requireNonBlank("PRIVATE_BUCKET_NAME", PRIVATE_BUCKET_NAME),
              clock()));

      return cachedOutboxProcessorService;
    }
  }

  public static FileEventApplicationServiceV1 fileEventApplicationService() {
    FileEventApplicationServiceV1 local = cachedFileEventApplicationService;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedFileEventApplicationService != null) return cachedFileEventApplicationService;

      DynamoDbClient dynamoDbClient = ddb();
      cachedFileEventApplicationService = new FileEventApplicationServiceImplV1(
          fileOutboxProcessorService(),
          workflowPayloadConverter(),
          () -> ProductExportWiring.commandOutboundPort(dynamoDbClient),
          () -> UserExportWiring.useOutboundPort(dynamoDbClient),
          () -> EmojiExportWiring.commandOutboundPort(dynamoDbClient),
          FileEventWiring::emojiFileEventService);
      return cachedFileEventApplicationService;
    }
  }

  public static EmojiFileEventServiceV1 emojiFileEventService() {
    EmojiFileEventServiceV1 local = cachedEmojiFileEventService;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedEmojiFileEventService != null) return cachedEmojiFileEventService;
      DynamoDbClient dynamoDbClient = ddb();
      cachedEmojiFileEventService = new EmojiFileEventServiceImplV1(
          dynamoDbClient,
          FILE_TABLE_NAME,
          requireNonBlank("PUBLIC_BUCKET_NAME", PUBLIC_BUCKET_NAME),
          clock(),
          new FileFactory(),
          outboxRepository(dynamoDbClient));
      return cachedEmojiFileEventService;
    }
  }

  private static FileOutboxWorkflowPayloadConverter workflowPayloadConverter() {
    FileOutboxWorkflowPayloadConverter local = cachedWorkflowPayloadConverter;
    if (local != null) return local;

    synchronized (FileEventWiring.class) {
      if (cachedWorkflowPayloadConverter != null) return cachedWorkflowPayloadConverter;

      cachedWorkflowPayloadConverter =
          new FileOutboxWorkflowPayloadConverter(JsonMapperFactory.defaultMapper());
      return cachedWorkflowPayloadConverter;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}

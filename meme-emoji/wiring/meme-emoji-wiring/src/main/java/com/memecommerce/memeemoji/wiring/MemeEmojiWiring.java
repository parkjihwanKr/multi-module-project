package com.memecommerce.memeemoji.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiTxnServiceImplV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.infra.export.MemeEmojiQueryOutboundPortImplV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiTxnServiceV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.memeemoji.app.ApproveMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.ApproveMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.app.ConfirmMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.ConfirmMemeEmojiPaymentApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.CreateMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.DeleteMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.DeleteMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.GetMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.GetMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.MemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.MemeEmojiNotificationOrchestrator;
import com.memecommerce.memeemoji.app.PatchMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.PatchMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.RejectMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.RejectMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.app.SubmitMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.port.app.SubmitMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiAtomicRepositoryImplV1;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiQueryRepositoryImplV1;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiTxnRepositoryImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiCommandServiceImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiQueryServiceImplV1;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.ApproveMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.ApproveMemeEmojiFinalPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.ConfirmPaymentPolicy;
import com.memecommerce.memeemoji.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.CreateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.CreateMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.CreateMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.CreateMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.GetMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPoliciesImplV1;
import com.memecommerce.memeemoji.port.policy.ModerateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.ModerateMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.PatchMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.PatchMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.RejectMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.RejectMemeEmojiFinalPolicyImplV1;
import com.memecommerce.memeemoji.port.policy.SoftDeleteMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.SoftDeleteMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiTxnRepositoryV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiWiring {
  private MemeEmojiWiring() {}

  private static final String MEME_EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJIS_TABLE"))
          .orElse("memecommerce-meme-emojis");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memecommerce-catalog-outbox");
  private static volatile DynamoDbClient cachedDdb;
  private static volatile String cachedMemeEmojisTableName;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile MemeEmojiFactory cachedMemeFactory;
  private static volatile MemeEmojiApplicationServiceV1 cachedApplicationService;
  private static volatile ApproveMemeEmojiApplicationServiceV1 cachedApproveApplicationService;
  private static volatile ConfirmMemeEmojiApplicationServiceV1 cachedConfirmApplicationService;
  private static volatile CreateMemeEmojiApplicationServiceV1 cachedCreateApplicationService;
  private static volatile DeleteMemeEmojiApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile GetMemeEmojiApplicationServiceV1 cachedGetApplicationService;
  private static volatile PatchMemeEmojiApplicationServiceV1 cachedPatchApplicationService;
  private static volatile RejectMemeEmojiApplicationServiceV1 cachedRejectApplicationService;
  private static volatile SubmitMemeEmojiApplicationServiceV1 cachedSubmitApplicationService;
  private static volatile MemeEmojiPolicies cachedMemeEmojiPolicies;
  private static volatile CreateMemeEmojiDraftPolicy cachedCreateDraftPolicy;
  private static volatile ApproveMemeEmojiDraftPolicy cachedApproveDraftPolicy;
  private static volatile RejectMemeEmojiDraftPolicy cachedRejectDraftPolicy;
  private static volatile CreateMemeEmojiPolicy cachedCreateMemeEmojiPolicy;
  private static volatile ApproveMemeEmojiFinalPolicy cachedApproveFinalPolicy;
  private static volatile RejectMemeEmojiFinalPolicy cachedRejectFinalPolicy;
  private static volatile GetMemeEmojiPolicy cachedGetMemeEmojiPolicy;
  private static volatile ModerateMemeEmojiDraftPolicy cachedModerateMemeEmojiDraftPolicy;
  private static volatile PatchMemeEmojiPolicy cachedPatchMemeEmojiPolicy;
  private static volatile SoftDeleteMemeEmojiPolicy cachedSoftDeleteMemeEmojiPolicy;
  private static volatile ConfirmPaymentPolicy cachedConfirmPaymentPolicy;
  private static volatile MemeEmojiQueryServiceV1 cachedQueryService;
  private static volatile MemeEmojiCommandServiceV1 cachedCommandService;
  private static volatile MemeEmojiTxnServiceV1 cachedTxnService;
  private static volatile MemeEmojiQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile MemeEmojiValidator cachedValidator;
  private static volatile MemeEmojiQueryRepositoryV1 cachedQueryRepository;
  private static volatile MemeEmojiAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile MemeEmojiTxnRepositoryV1 cachedTxnRepository;
  private static volatile MemeEmojiNotificationOrchestrator cachedNotificationOrchestrator;

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty())
      throw new IllegalStateException("Missing required env: " + name);
    return value.trim();
  }

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedDdb == null) cachedDdb = AwsClients.DDB;
      return cachedDdb;
    }
  }

  public static DynamoDbClient dynamoDbClient() {
    return ddb();
  }

  public static String tableName() {
    String local = cachedMemeEmojisTableName;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeEmojisTableName == null) {
        cachedMemeEmojisTableName = requireNonBlank("MEME_EMOJIS_TABLE", MEME_EMOJIS_TABLE);
      }
      return cachedMemeEmojisTableName;
    }
  }

  private static Clock clock() {
    return PlatformClocks.utc();
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  public static MemeEmojiFactory factory() {
    MemeEmojiFactory local = cachedMemeFactory;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeFactory == null) cachedMemeFactory = new MemeEmojiFactory();
      return cachedMemeFactory;
    }
  }

  public static MemeEmojiValidator validator() {
    MemeEmojiValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedValidator == null) cachedValidator = new MemeEmojiValidator();
      return cachedValidator;
    }
  }

  public static MemeEmojiPolicies memeEmojiPolicy() {
    MemeEmojiPolicies local = cachedMemeEmojiPolicies;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeEmojiPolicies == null) {
        cachedMemeEmojiPolicies = new MemeEmojiPoliciesImplV1(
            createDraftPolicy(),
            approveDraftPolicy(),
            rejectDraftPolicy(),
            createMemeEmojiPolicy(),
            approveFinalPolicy(),
            rejectFinalPolicy(),
            getMemeEmojiPolicy(),
            moderateMemeEmojiDraftPolicy(),
            patchMemeEmojiPolicy(),
            softDeleteMemeEmojiPolicy(),
            confirmPaymentPolicy());
      }
      return cachedMemeEmojiPolicies;
    }
  }

  public static ConfirmPaymentPolicy confirmPaymentPolicy() {
    if (cachedConfirmPaymentPolicy != null) return cachedConfirmPaymentPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedConfirmPaymentPolicy == null) {
        cachedConfirmPaymentPolicy = new ConfirmPaymentPolicyImplV1();
      }
      return cachedConfirmPaymentPolicy;
    }
  }

  public static CreateMemeEmojiDraftPolicy createDraftPolicy() {
    if (cachedCreateDraftPolicy != null) return cachedCreateDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCreateDraftPolicy == null) {
        cachedCreateDraftPolicy = new CreateMemeEmojiDraftPolicyImplV1();
      }
      return cachedCreateDraftPolicy;
    }
  }

  public static ApproveMemeEmojiDraftPolicy approveDraftPolicy() {
    if (cachedApproveDraftPolicy != null) return cachedApproveDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApproveDraftPolicy == null) cachedApproveDraftPolicy = new ApproveMemeEmojiDraftPolicyImplV1();
      return cachedApproveDraftPolicy;
    }
  }

  public static RejectMemeEmojiDraftPolicy rejectDraftPolicy() {
    if (cachedRejectDraftPolicy != null) return cachedRejectDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRejectDraftPolicy == null) cachedRejectDraftPolicy = new RejectMemeEmojiDraftPolicyImplV1();
      return cachedRejectDraftPolicy;
    }
  }

  public static CreateMemeEmojiPolicy createMemeEmojiPolicy() {
    if (cachedCreateMemeEmojiPolicy != null) return cachedCreateMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCreateMemeEmojiPolicy == null) cachedCreateMemeEmojiPolicy = new CreateMemeEmojiPolicyImplV1();
      return cachedCreateMemeEmojiPolicy;
    }
  }

  public static ApproveMemeEmojiFinalPolicy approveFinalPolicy() {
    if (cachedApproveFinalPolicy != null) return cachedApproveFinalPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApproveFinalPolicy == null) cachedApproveFinalPolicy = new ApproveMemeEmojiFinalPolicyImplV1();
      return cachedApproveFinalPolicy;
    }
  }

  public static RejectMemeEmojiFinalPolicy rejectFinalPolicy() {
    if (cachedRejectFinalPolicy != null) return cachedRejectFinalPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRejectFinalPolicy == null) cachedRejectFinalPolicy = new RejectMemeEmojiFinalPolicyImplV1();
      return cachedRejectFinalPolicy;
    }
  }

  public static GetMemeEmojiPolicy getMemeEmojiPolicy() {
    if (cachedGetMemeEmojiPolicy != null) return cachedGetMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedGetMemeEmojiPolicy == null) cachedGetMemeEmojiPolicy = new GetMemeEmojiPolicyImplV1();
      return cachedGetMemeEmojiPolicy;
    }
  }

  public static ModerateMemeEmojiDraftPolicy moderateMemeEmojiDraftPolicy() {
    if (cachedModerateMemeEmojiDraftPolicy != null) return cachedModerateMemeEmojiDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedModerateMemeEmojiDraftPolicy == null) {
        cachedModerateMemeEmojiDraftPolicy = new ModerateMemeEmojiDraftPolicyImplV1();
      }
      return cachedModerateMemeEmojiDraftPolicy;
    }
  }

  public static PatchMemeEmojiPolicy patchMemeEmojiPolicy() {
    if (cachedPatchMemeEmojiPolicy != null) return cachedPatchMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedPatchMemeEmojiPolicy == null) cachedPatchMemeEmojiPolicy = new PatchMemeEmojiPolicyImplV1();
      return cachedPatchMemeEmojiPolicy;
    }
  }

  public static SoftDeleteMemeEmojiPolicy softDeleteMemeEmojiPolicy() {
    if (cachedSoftDeleteMemeEmojiPolicy != null) return cachedSoftDeleteMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedSoftDeleteMemeEmojiPolicy == null) {
        cachedSoftDeleteMemeEmojiPolicy = new SoftDeleteMemeEmojiPolicyImplV1();
      }
      return cachedSoftDeleteMemeEmojiPolicy;
    }
  }

  public static MemeEmojiQueryRepositoryV1 queryRepository() {
    if (cachedQueryRepository != null) return cachedQueryRepository;
    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new MemeEmojiQueryRepositoryImplV1(
            dynamoDbClient(), tableName(), objectMapper(), validator());
      }
      return cachedQueryRepository;
    }
  }

  public static MemeEmojiAtomicRepositoryV1 atomicRepository() {
    if (cachedAtomicRepository != null) return cachedAtomicRepository;
    synchronized (MemeEmojiWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository = new MemeEmojiAtomicRepositoryImplV1(
            dynamoDbClient(), tableName(), validator());
      }
      return cachedAtomicRepository;
    }
  }

  public static MemeEmojiTxnRepositoryV1 txnRepository() {
    if (cachedTxnRepository != null) return cachedTxnRepository;
    synchronized (MemeEmojiWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository = new MemeEmojiTxnRepositoryImplV1(
            dynamoDbClient(),
            tableName(),
            requireNonBlank("COMMERCE_CATALOG_OUTBOX_TABLE", COMMERCE_CATALOG_OUTBOX_TABLE),
            validator());
      }
      return cachedTxnRepository;
    }
  }

  public static MemeEmojiQueryServiceV1 queryService() {
    if (cachedQueryService != null) return cachedQueryService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryService == null) cachedQueryService = new MemeEmojiQueryServiceImplV1(queryRepository());
      return cachedQueryService;
    }
  }

  public static MemeEmojiCommandServiceV1 commandService() {
    if (cachedCommandService != null) return cachedCommandService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new MemeEmojiCommandServiceImplV1(
            clock(), factory(), atomicRepository(), txnRepository());
      }
      return cachedCommandService;
    }
  }

  public static MemeEmojiTxnServiceV1 txnService() {
    if (cachedTxnService != null) return cachedTxnService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedTxnService == null) {
        cachedTxnService = new MemeEmojiTxnServiceImplV1(clock(), txnRepository());
      }
      return cachedTxnService;
    }
  }

  public static MemeEmojiQueryOutboundPortV1 queryOutboundPort() {
    if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;
    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort
            = new MemeEmojiQueryOutboundPortImplV1(queryRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static MemeEmojiNotificationOrchestrator notificationOrchestrator(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort
  ) {
    if (cachedNotificationOrchestrator != null) return cachedNotificationOrchestrator;
    synchronized (MemeEmojiWiring.class) {
      if (cachedNotificationOrchestrator == null) {
        cachedNotificationOrchestrator = new MemeEmojiNotificationOrchestrator(
            userQueryOutboundPort,
            notificationCommandOutboundPort);
      }
      return cachedNotificationOrchestrator;
    }
  }

  public static CreateMemeEmojiApplicationServiceV1 createApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    if (cachedCreateApplicationService != null) return cachedCreateApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCreateApplicationService == null) {
        cachedCreateApplicationService = new CreateMemeEmojiApplicationServiceImplV1(
            clock(),
            commandService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            notificationOrchestrator(
                userQueryOutboundPort, notificationCommandOutboundPort),
            commerceCatalogOutboxOutboundPort);
      }
      return cachedCreateApplicationService;
    }
  }

  public static SubmitMemeEmojiApplicationServiceV1 submitApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    if (cachedSubmitApplicationService != null) return cachedSubmitApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedSubmitApplicationService == null) {
        cachedSubmitApplicationService = new SubmitMemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            fileOutboundPort,
            notificationOrchestrator(userQueryOutboundPort, notificationCommandOutboundPort));
      }
      return cachedSubmitApplicationService;
    }
  }

  public static ApproveMemeEmojiApplicationServiceV1 approveApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    if (cachedApproveApplicationService != null) return cachedApproveApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApproveApplicationService == null) {
        cachedApproveApplicationService = new ApproveMemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            txnService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            notificationOrchestrator(userQueryOutboundPort, notificationCommandOutboundPort),
            commerceCatalogOutboxOutboundPort);
      }
      return cachedApproveApplicationService;
    }
  }

  public static RejectMemeEmojiApplicationServiceV1 rejectApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    if (cachedRejectApplicationService != null) return cachedRejectApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRejectApplicationService == null) {
        cachedRejectApplicationService = new RejectMemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            txnService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            notificationOrchestrator(userQueryOutboundPort, notificationCommandOutboundPort),
            commerceCatalogOutboxOutboundPort);
      }
      return cachedRejectApplicationService;
    }
  }

  public static PatchMemeEmojiApplicationServiceV1 patchApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    if (cachedPatchApplicationService != null) return cachedPatchApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedPatchApplicationService == null) {
        cachedPatchApplicationService = new PatchMemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            fileOutboundPort,
            commerceCatalogOutboxOutboundPort);
      }
      return cachedPatchApplicationService;
    }
  }

  public static GetMemeEmojiApplicationServiceV1 getApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    if (cachedGetApplicationService != null) return cachedGetApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedGetApplicationService == null) {
        cachedGetApplicationService = new GetMemeEmojiApplicationServiceImplV1(
            queryService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort);
      }
      return cachedGetApplicationService;
    }
  }

  public static DeleteMemeEmojiApplicationServiceV1 deleteApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    if (cachedDeleteApplicationService != null) return cachedDeleteApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedDeleteApplicationService == null) {
        cachedDeleteApplicationService = new DeleteMemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            memeEmojiPolicy(),
            userQueryOutboundPort);
      }
      return cachedDeleteApplicationService;
    }
  }

  public static ConfirmMemeEmojiApplicationServiceV1 confirmApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService) {
    if (cachedConfirmApplicationService != null) return cachedConfirmApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedConfirmApplicationService == null) {
        cachedConfirmApplicationService = new ConfirmMemeEmojiPaymentApplicationServiceImplV1(
            queryService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            paymentCommandOutboundPort,
            paymentProviderGatewayService);
      }
      return cachedConfirmApplicationService;
    }
  }

  public static MemeEmojiApplicationServiceV1 applicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    if (cachedApplicationService != null) return cachedApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new MemeEmojiApplicationServiceImplV1(
            approveApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                notificationCommandOutboundPort,
                commerceCatalogOutboxOutboundPort),
            confirmApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                paymentCommandOutboundPort,
                paymentProviderGatewayService),
            createApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                fileOutboundPort,
                notificationCommandOutboundPort,
                commerceCatalogOutboxOutboundPort),
            deleteApplicationService(userQueryOutboundPort),
            getApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort),
            patchApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                fileOutboundPort,
                commerceCatalogOutboxOutboundPort),
            rejectApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                notificationCommandOutboundPort,
                commerceCatalogOutboxOutboundPort),
            submitApplicationService(
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                fileOutboundPort,
                notificationCommandOutboundPort));
      }
      return cachedApplicationService;
    }
  }
}

package com.memecommerce.memeemoji.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.wiring.MemeWiring;
import com.memecommerce.memeemoji.app.ApproveMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.CreateMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.DeleteMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.GetMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.MemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.MemeEmojiNotificationOrchestrator;
import com.memecommerce.memeemoji.app.PatchMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.RefundMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.RejectMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.SubmitMemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPoliciesImplV1;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.get.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.get.GetMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.patch.PatchMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.patch.PatchMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.refund.RefundMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.refund.RefundMemeEmojiPolicyImpl;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiFinalPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.softdelete.SoftDeleteMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.softdelete.SoftDeleteMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.update.ModerateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.update.ModerateMemeEmojiDraftPolicyImplV1;
import com.memecommerce.memeemoji.contract.app.ApproveMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.DeleteMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.GetMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.PatchMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.RefundMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.RejectMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.app.SubmitMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiAtomicRepositoryImplV1;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiQueryRepositoryImplV1;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiTxnRepositoryImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiCommandServiceImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiQueryServiceImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiTxnServiceImplV1;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.port.repository.MemeEmojiTxnRepositoryV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiTxnServiceV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiWiring {
  private MemeEmojiWiring() {}

  private static final String MEME_EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJIS_TABLE"))
          .orElse("memeowhub-meme-emojis");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");
  private static volatile String cachedMemeEmojisTableName;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile MemeEmojiFactory cachedMemeFactory;
  private static volatile MemeEmojiApplicationServiceV1 cachedApplicationService;
  private static volatile ApproveMemeEmojiApplicationServiceV1 cachedApproveApplicationService;
  private static volatile CreateMemeEmojiApplicationServiceV1 cachedCreateApplicationService;
  private static volatile DeleteMemeEmojiApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile GetMemeEmojiApplicationServiceV1 cachedGetApplicationService;
  private static volatile PatchMemeEmojiApplicationServiceV1 cachedPatchApplicationService;
  private static volatile RejectMemeEmojiApplicationServiceV1 cachedRejectApplicationService;
  private static volatile RefundMemeEmojiApplicationServiceV1 cachedRefundApplicationService;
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
  private static volatile RefundMemeEmojiPolicy cachedRefundMemeEmojiPolicy;
  private static volatile MemeEmojiQueryServiceV1 cachedQueryService;
  private static volatile MemeEmojiCommandServiceV1 cachedCommandService;
  private static volatile MemeEmojiTxnServiceV1 cachedTxnService;
  private static volatile MemeEmojiValidator cachedValidator;
  private static volatile MemeEmojiQueryRepositoryV1 cachedQueryRepository;
  private static volatile MemeEmojiAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile MemeEmojiTxnRepositoryV1 cachedTxnRepository;
  private static volatile MemeEmojiNotificationOrchestrator cachedNotificationOrchestrator;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty())
      throw new IllegalStateException("Missing required env: " + name);
    return value.trim();
  }
  
  
  private static String tableName() {
    String local = cachedMemeEmojisTableName;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeEmojisTableName == null) {
        cachedMemeEmojisTableName = requireNonBlank("MEME_EMOJIS_TABLE", MEME_EMOJIS_TABLE);
      }
      return cachedMemeEmojisTableName;
    }
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  private static MemeEmojiFactory factory() {
    MemeEmojiFactory local = cachedMemeFactory;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeFactory == null) cachedMemeFactory = new MemeEmojiFactory();
      return cachedMemeFactory;
    }
  }

  private static MemeEmojiValidator validator() {
    MemeEmojiValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (MemeEmojiWiring.class) {
      if (cachedValidator == null) cachedValidator = new MemeEmojiValidator();
      return cachedValidator;
    }
  }

  private static MemeEmojiPolicies memeEmojiPolicy() {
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
            refundMemeEmojiPolicy());
      }
      return cachedMemeEmojiPolicies;
    }
  }

  private static CreateMemeEmojiDraftPolicy createDraftPolicy() {
    if (cachedCreateDraftPolicy != null) return cachedCreateDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCreateDraftPolicy == null) {
        cachedCreateDraftPolicy = new CreateMemeEmojiDraftPolicyImplV1();
      }
      return cachedCreateDraftPolicy;
    }
  }

  private static ApproveMemeEmojiDraftPolicy approveDraftPolicy() {
    if (cachedApproveDraftPolicy != null) return cachedApproveDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApproveDraftPolicy == null) cachedApproveDraftPolicy = new ApproveMemeEmojiDraftPolicyImplV1();
      return cachedApproveDraftPolicy;
    }
  }

  private static RejectMemeEmojiDraftPolicy rejectDraftPolicy() {
    if (cachedRejectDraftPolicy != null) return cachedRejectDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRejectDraftPolicy == null) cachedRejectDraftPolicy = new RejectMemeEmojiDraftPolicyImplV1();
      return cachedRejectDraftPolicy;
    }
  }

  private static CreateMemeEmojiPolicy createMemeEmojiPolicy() {
    if (cachedCreateMemeEmojiPolicy != null) return cachedCreateMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCreateMemeEmojiPolicy == null) cachedCreateMemeEmojiPolicy = new CreateMemeEmojiPolicyImplV1();
      return cachedCreateMemeEmojiPolicy;
    }
  }

  private static ApproveMemeEmojiFinalPolicy approveFinalPolicy() {
    if (cachedApproveFinalPolicy != null) return cachedApproveFinalPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApproveFinalPolicy == null) cachedApproveFinalPolicy = new ApproveMemeEmojiFinalPolicyImplV1();
      return cachedApproveFinalPolicy;
    }
  }

  private static RejectMemeEmojiFinalPolicy rejectFinalPolicy() {
    if (cachedRejectFinalPolicy != null) return cachedRejectFinalPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRejectFinalPolicy == null) cachedRejectFinalPolicy = new RejectMemeEmojiFinalPolicyImplV1();
      return cachedRejectFinalPolicy;
    }
  }

  private static GetMemeEmojiPolicy getMemeEmojiPolicy() {
    if (cachedGetMemeEmojiPolicy != null) return cachedGetMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedGetMemeEmojiPolicy == null) cachedGetMemeEmojiPolicy = new GetMemeEmojiPolicyImplV1();
      return cachedGetMemeEmojiPolicy;
    }
  }

  private static ModerateMemeEmojiDraftPolicy moderateMemeEmojiDraftPolicy() {
    if (cachedModerateMemeEmojiDraftPolicy != null) return cachedModerateMemeEmojiDraftPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedModerateMemeEmojiDraftPolicy == null) {
        cachedModerateMemeEmojiDraftPolicy = new ModerateMemeEmojiDraftPolicyImplV1();
      }
      return cachedModerateMemeEmojiDraftPolicy;
    }
  }

  private static PatchMemeEmojiPolicy patchMemeEmojiPolicy() {
    if (cachedPatchMemeEmojiPolicy != null) return cachedPatchMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedPatchMemeEmojiPolicy == null) cachedPatchMemeEmojiPolicy = new PatchMemeEmojiPolicyImplV1();
      return cachedPatchMemeEmojiPolicy;
    }
  }

  private static SoftDeleteMemeEmojiPolicy softDeleteMemeEmojiPolicy() {
    if (cachedSoftDeleteMemeEmojiPolicy != null) return cachedSoftDeleteMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedSoftDeleteMemeEmojiPolicy == null) {
        cachedSoftDeleteMemeEmojiPolicy = new SoftDeleteMemeEmojiPolicyImplV1();
      }
      return cachedSoftDeleteMemeEmojiPolicy;
    }
  }

  private static RefundMemeEmojiPolicy refundMemeEmojiPolicy() {
    if (cachedRefundMemeEmojiPolicy != null) return cachedRefundMemeEmojiPolicy;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRefundMemeEmojiPolicy == null) {
        cachedRefundMemeEmojiPolicy = new RefundMemeEmojiPolicyImpl();
      }
      return cachedRefundMemeEmojiPolicy;
    }
  }

  private static MemeEmojiQueryRepositoryV1 queryRepository() {
    if (cachedQueryRepository != null) return cachedQueryRepository;
    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new MemeEmojiQueryRepositoryImplV1(
            ddbClient(), tableName(), objectMapper(), validator());
      }
      return cachedQueryRepository;
    }
  }

  private static MemeEmojiAtomicRepositoryV1 atomicRepository() {
    if (cachedAtomicRepository != null) return cachedAtomicRepository;
    synchronized (MemeEmojiWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository = new MemeEmojiAtomicRepositoryImplV1(
            ddbClient(), tableName(), validator());
      }
      return cachedAtomicRepository;
    }
  }

  private static MemeEmojiTxnRepositoryV1 txnRepository() {
    if (cachedTxnRepository != null) return cachedTxnRepository;
    synchronized (MemeEmojiWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository = new MemeEmojiTxnRepositoryImplV1(
            ddbClient(),
            tableName(),
            requireNonBlank("COMMERCE_CATALOG_OUTBOX_TABLE", COMMERCE_CATALOG_OUTBOX_TABLE),
            validator());
      }
      return cachedTxnRepository;
    }
  }

  private static MemeEmojiQueryServiceV1 queryService() {
    if (cachedQueryService != null) return cachedQueryService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryService == null) cachedQueryService = new MemeEmojiQueryServiceImplV1(queryRepository());
      return cachedQueryService;
    }
  }

  private static MemeEmojiCommandServiceV1 commandService() {
    if (cachedCommandService != null) return cachedCommandService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new MemeEmojiCommandServiceImplV1(
            clock(), factory(), atomicRepository(), txnRepository());
      }
      return cachedCommandService;
    }
  }

  private static MemeEmojiTxnServiceV1 txnService() {
    if (cachedTxnService != null) return cachedTxnService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedTxnService == null) {
        cachedTxnService = new MemeEmojiTxnServiceImplV1(clock(), txnRepository());
      }
      return cachedTxnService;
    }
  }

  private static MemeEmojiNotificationOrchestrator notificationOrchestrator(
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

  private static CreateMemeEmojiApplicationServiceV1 createApplicationService(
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

  private static SubmitMemeEmojiApplicationServiceV1 submitApplicationService(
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

  private static ApproveMemeEmojiApplicationServiceV1 approveApplicationService(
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

  private static RejectMemeEmojiApplicationServiceV1 rejectApplicationService(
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

  private static PatchMemeEmojiApplicationServiceV1 patchApplicationService(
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

  private static GetMemeEmojiApplicationServiceV1 getApplicationService(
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
            userQueryOutboundPort,
            CommerceMetricExportWiring.commandOutboundPort());
      }
      return cachedGetApplicationService;
    }
  }

  private static DeleteMemeEmojiApplicationServiceV1 deleteApplicationService(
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

  private static RefundMemeEmojiApplicationServiceV1 refundApplicationService(
      PaymentOutboundPortV1 paymentOutboundPort
  ) {
    if (cachedRefundApplicationService != null) return cachedRefundApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedRefundApplicationService == null) {
        cachedRefundApplicationService = new RefundMemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            memeEmojiPolicy(),
            paymentOutboundPort
        );
      }
      return cachedRefundApplicationService;
    }
  }

  public static MemeEmojiApplicationServiceV1 applicationService() {
    if (cachedApplicationService != null) return cachedApplicationService;
    synchronized (MemeEmojiWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new MemeEmojiApplicationServiceImplV1(
            approveApplicationService(
                MemeWiring.queryOutboundPort(),
                EmojiExportWiring.queryOutboundPort(),
                UserExportWiring.useOutboundPort(ddbClient()),
                null,
                null),
            createApplicationService(
                MemeWiring.queryOutboundPort(),
                EmojiExportWiring.queryOutboundPort(),
                UserExportWiring.useOutboundPort(ddbClient()),
                FileExportWiring.outboundPort(),
                null,
                null),
            deleteApplicationService(UserExportWiring.useOutboundPort(ddbClient())),
            getApplicationService(
                MemeWiring.queryOutboundPort(),
                EmojiExportWiring.queryOutboundPort(),
                UserExportWiring.useOutboundPort(ddbClient())),
            patchApplicationService(
                MemeWiring.queryOutboundPort(),
                EmojiExportWiring.queryOutboundPort(),
                UserExportWiring.useOutboundPort(ddbClient()),
                FileExportWiring.outboundPort(),
                null),
            rejectApplicationService(
                MemeWiring.queryOutboundPort(),
                EmojiExportWiring.queryOutboundPort(),
                UserExportWiring.useOutboundPort(ddbClient()),
                null,
                null),
            submitApplicationService(
                MemeWiring.queryOutboundPort(),
                EmojiExportWiring.queryOutboundPort(),
                UserExportWiring.useOutboundPort(ddbClient()),
                FileExportWiring.outboundPort(),
                null),
            refundApplicationService(
                PaymentExportWiring.paymentOutboundPort()
            ));
      }
      return cachedApplicationService;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiWiring.class) {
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
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
}

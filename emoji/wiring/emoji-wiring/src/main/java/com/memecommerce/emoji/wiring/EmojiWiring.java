package com.memecommerce.emoji.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.emoji.app.CreateEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.DeleteEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.EmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.GetEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.PatchEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.RefundEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.app.policy.get.GetEmojiPolicy;
import com.memecommerce.emoji.app.policy.get.GetEmojiPolicyImplV1;
import com.memecommerce.emoji.app.policy.patch.ApproveEmojiPolicy;
import com.memecommerce.emoji.app.policy.patch.ApproveEmojiPolicyImplV1;
import com.memecommerce.emoji.app.policy.patch.PatchEmojiImagePolicy;
import com.memecommerce.emoji.app.policy.patch.PatchEmojiImagePolicyImplV1;
import com.memecommerce.emoji.app.policy.patch.PatchEmojiPolicy;
import com.memecommerce.emoji.app.policy.patch.PatchEmojiPolicyImplV1;
import com.memecommerce.emoji.app.policy.patch.ReplacePrimaryEmojiImagePolicy;
import com.memecommerce.emoji.app.policy.patch.ReplacePrimaryEmojiImagePolicyImplV1;
import com.memecommerce.emoji.app.policy.refund.RefundEmojiPolicy;
import com.memecommerce.emoji.app.policy.refund.RefundEmojiPolicyImplV1;
import com.memecommerce.emoji.app.policy.softdelete.SoftDeleteEmojiPolicy;
import com.memecommerce.emoji.app.policy.softdelete.SoftDeleteEmojiPolicyImplV1;
import com.memecommerce.emoji.domain.factory.EmojiFactory;
import com.memecommerce.emoji.infra.codec.EmojiCursorCodec;
import com.memecommerce.emoji.infra.export.EmojiQueryOutboundPortImplV1;
import com.memecommerce.emoji.infra.repository.EmojiQueryRepositoryImplV2;
import com.memecommerce.emoji.infra.repository.EmojiTxnRepositoryImplV1;
import com.memecommerce.emoji.infra.service.EmojiQueryServiceImplV1;
import com.memecommerce.emoji.infra.service.EmojiTxnServiceImplV1;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.app.CreateEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.GetEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.RefundEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.repository.EmojiTxnRepositoryV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiWiring {
  private EmojiWiring() {}

  private static final String EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("EMOJIS_TABLE"))
          .orElse("memeowhub-emojis");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile EmojiFactory cachedFactory;
  private static volatile EmojiValidator cachedValidator;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile EmojiCursorCodec emojiCursorCodec;
  private static volatile EmojiQueryRepositoryV2 cachedQueryRepository;
  private static volatile EmojiTxnRepositoryV1 cachedTxnRepository;
  private static volatile EmojiQueryServiceV1 cachedQueryService;
  private static volatile EmojiTxnServiceV1 cachedCommandService;
  private static volatile EmojiApplicationServiceV1 cachedApplicationService;
  private static volatile CreateEmojiApplicationServiceV1 cachedCreateApplicationService;
  private static volatile GetEmojiApplicationServiceV1 cachedGetApplicationService;
  private static volatile PatchEmojiApplicationServiceV1 cachedPatchApplicationService;
  private static volatile DeleteEmojiApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile RefundEmojiApplicationServiceV1 cachedRefundApplicationService;
  private static volatile EmojiQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile PatchEmojiPolicy cachedPatchEmojiPolicy;
  private static volatile PatchEmojiImagePolicy cachedPatchEmojiImagePolicy;
  private static volatile ApproveEmojiPolicy cachedApproveEmojiPolicy;
  private static volatile GetEmojiPolicy cachedGetEmojiPolicy;
  private static volatile SoftDeleteEmojiPolicy cachedSoftDeleteEmojiPolicy;
  private static volatile ReplacePrimaryEmojiImagePolicy cachedReplacePrimaryEmojiImagePolicy;
  private static volatile RefundEmojiPolicy cachedRefundEmojiPolicy;
  private static volatile EmojiPolicies cachedPolicies;

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedDdb == null) {
        cachedDdb = AwsClients.DDB;
      }
      return cachedDdb;
    }
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static EmojiFactory factory() {
    EmojiFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new EmojiFactory();
      }
      return cachedFactory;
    }
  }

  private static EmojiValidator validator() {
    EmojiValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new EmojiValidator();
      }
      return cachedValidator;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static EmojiCursorCodec cursorCodec(){
    EmojiCursorCodec local = emojiCursorCodec;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (emojiCursorCodec == null) {
        emojiCursorCodec = new EmojiCursorCodec(objectMapper());
      }
      return emojiCursorCodec;
    }
  }

  public static EmojiQueryRepositoryV2 queryRepository() {
    EmojiQueryRepositoryV2 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new EmojiQueryRepositoryImplV2(
            EMOJIS_TABLE,
            ddb(),
            cursorCodec(),
            validator());
      }
      return cachedQueryRepository;
    }
  }

  public static EmojiTxnRepositoryV1 txnRepository() {
    EmojiTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository = new EmojiTxnRepositoryImplV1(
            EMOJIS_TABLE, COMMERCE_CATALOG_OUTBOX_TABLE, ddb(), validator());
      }
      return cachedTxnRepository;
    }
  }

  public static EmojiQueryServiceV1 queryService() {
    EmojiQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;

      cachedQueryService = new EmojiQueryServiceImplV1(queryRepository());
      return cachedQueryService;
    }
  }

  public static EmojiTxnServiceV1 commandService() {
    EmojiTxnServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;

      cachedCommandService = new EmojiTxnServiceImplV1(
          clock(),
          factory(),
          txnRepository());
      return cachedCommandService;
    }
  }

  public static EmojiQueryOutboundPortV1 queryOutboundPort() {
    EmojiQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;

      cachedQueryOutboundPort = new EmojiQueryOutboundPortImplV1(queryRepository());
      return cachedQueryOutboundPort;
    }
  }

  private static PatchEmojiPolicy patchEmojiPolicy() {
    PatchEmojiPolicy local = cachedPatchEmojiPolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedPatchEmojiPolicy != null) return cachedPatchEmojiPolicy;

      cachedPatchEmojiPolicy = new PatchEmojiPolicyImplV1();
      return cachedPatchEmojiPolicy;
    }
  }

  private static PatchEmojiImagePolicy patchEmojiImagePolicy() {
    PatchEmojiImagePolicy local = cachedPatchEmojiImagePolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedPatchEmojiImagePolicy != null) return cachedPatchEmojiImagePolicy;

      cachedPatchEmojiImagePolicy = new PatchEmojiImagePolicyImplV1();
      return cachedPatchEmojiImagePolicy;
    }
  }

  private static ApproveEmojiPolicy approveEmojiPolicy() {
    ApproveEmojiPolicy local = cachedApproveEmojiPolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedApproveEmojiPolicy != null) return cachedApproveEmojiPolicy;

      cachedApproveEmojiPolicy = new ApproveEmojiPolicyImplV1();
      return cachedApproveEmojiPolicy;
    }
  }

  private static GetEmojiPolicy getEmojiPolicy() {
    GetEmojiPolicy local = cachedGetEmojiPolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedGetEmojiPolicy != null) return cachedGetEmojiPolicy;

      cachedGetEmojiPolicy = new GetEmojiPolicyImplV1();
      return cachedGetEmojiPolicy;
    }
  }

  private static SoftDeleteEmojiPolicy softDeleteEmojiPolicy() {
    SoftDeleteEmojiPolicy local = cachedSoftDeleteEmojiPolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedSoftDeleteEmojiPolicy != null) return cachedSoftDeleteEmojiPolicy;

      cachedSoftDeleteEmojiPolicy = new SoftDeleteEmojiPolicyImplV1();
      return cachedSoftDeleteEmojiPolicy;
    }
  }

  private static ReplacePrimaryEmojiImagePolicy replacePrimaryEmojiImagePolicy() {
    ReplacePrimaryEmojiImagePolicy local = cachedReplacePrimaryEmojiImagePolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedReplacePrimaryEmojiImagePolicy != null) {
        return cachedReplacePrimaryEmojiImagePolicy;
      }

      cachedReplacePrimaryEmojiImagePolicy = new ReplacePrimaryEmojiImagePolicyImplV1();
      return cachedReplacePrimaryEmojiImagePolicy;
    }
  }

  private static RefundEmojiPolicy refundEmojiPolicy() {
    RefundEmojiPolicy local = cachedRefundEmojiPolicy;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedRefundEmojiPolicy != null) return cachedRefundEmojiPolicy;

      cachedRefundEmojiPolicy = new RefundEmojiPolicyImplV1();
      return cachedRefundEmojiPolicy;
    }
  }

  private static EmojiPolicies policies() {
    EmojiPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedPolicies != null) return cachedPolicies;

      cachedPolicies = new EmojiPolicies(
          patchEmojiPolicy(),
          patchEmojiImagePolicy(),
          approveEmojiPolicy(),
          getEmojiPolicy(),
          softDeleteEmojiPolicy(),
          replacePrimaryEmojiImagePolicy(),
          refundEmojiPolicy());
      return cachedPolicies;
    }
  }

  public static CreateEmojiApplicationServiceV1 createApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    CreateEmojiApplicationServiceV1 local = cachedCreateApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedCreateApplicationService != null) return cachedCreateApplicationService;

      cachedCreateApplicationService = new CreateEmojiApplicationServiceImplV1(
          clock(),
          userQueryOutboundPort,
          fileOutboundPort,
          commandService(),
          commerceCatalogOutboxOutboundPort);
      return cachedCreateApplicationService;
    }
  }

  public static GetEmojiApplicationServiceV1 getApplicationService() {
    GetEmojiApplicationServiceV1 local = cachedGetApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedGetApplicationService != null) return cachedGetApplicationService;

      cachedGetApplicationService = new GetEmojiApplicationServiceImplV1(
          policies(),
          queryService(),
          CommerceMetricExportWiring.commandOutboundPort());
      return cachedGetApplicationService;
    }
  }

  public static PatchEmojiApplicationServiceV1 patchApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    PatchEmojiApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedPatchApplicationService != null) return cachedPatchApplicationService;

      cachedPatchApplicationService = new PatchEmojiApplicationServiceImplV1(
          policies(),
          userQueryOutboundPort,
          fileOutboundPort,
          queryService(),
          commandService(),
          notificationCommandOutboundPort,
          commerceCatalogOutboxOutboundPort);
      return cachedPatchApplicationService;
    }
  }

  public static DeleteEmojiApplicationServiceV1 deleteApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort
  ) {
    DeleteEmojiApplicationServiceV1 local = cachedDeleteApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedDeleteApplicationService != null) return cachedDeleteApplicationService;

      cachedDeleteApplicationService = new DeleteEmojiApplicationServiceImplV1(
          policies(),
          queryService(),
          commandService(),
          userQueryOutboundPort,
          commerceCatalogOutboxOutboundPort);
      return cachedDeleteApplicationService;
    }
  }

  public static RefundEmojiApplicationServiceV1 refundApplicationService(
      PaymentOutboundPortV1 paymentOutboundPort
  ) {
    RefundEmojiApplicationServiceV1 local = cachedRefundApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedRefundApplicationService != null) return cachedRefundApplicationService;

      cachedRefundApplicationService = new RefundEmojiApplicationServiceImplV1(
          queryService(),
          commandService(),
          policies(),
          paymentOutboundPort);
      return cachedRefundApplicationService;
    }
  }

  public static EmojiApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort,
      PaymentOutboundPortV1 paymentOutboundPort
  ) {
    EmojiApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new EmojiApplicationServiceImplV1(
          createApplicationService(
              userQueryOutboundPort,
              fileOutboundPort,
              commerceCatalogOutboxOutboundPort),
          getApplicationService(),
          patchApplicationService(
              userQueryOutboundPort,
              fileOutboundPort,
              notificationCommandOutboundPort,
              commerceCatalogOutboxOutboundPort),
          deleteApplicationService(userQueryOutboundPort, commerceCatalogOutboxOutboundPort),
          refundApplicationService(paymentOutboundPort));
      return cachedApplicationService;
    }
  }
}

package com.memecommerce.memeemoji.wiring;

import com.memecommerce.settlement.wiring.SettlementWiring;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.wiring.CommerceCatalogOutboxWiring;
import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.common.utils.ProfanityFilter;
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
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByAdminPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByAdminPolicyImplV1;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByRequesterPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByRequesterPolicyImplV1;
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
import com.memecommerce.notification.wiring.NotificationWiring;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiWiring {
  private MemeEmojiWiring() {}

  private static final String MEME_EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJIS_TABLE"))
          .orElse("memeowhub-meme-emojis");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");
  private static final LazyWiring<String> cachedMemeEmojisTableName =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<CreateMemeEmojiApplicationServiceV1>
      cachedCreateDraftApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<ApproveMemeEmojiApplicationServiceV1>
      cachedApproveApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<DeleteMemeEmojiApplicationServiceV1>
      cachedDeleteApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<GetMemeEmojiApplicationServiceV1> cachedGetApplicationService =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<PatchMemeEmojiApplicationServiceV1>
      cachedPatchApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<RejectMemeEmojiApplicationServiceV1>
      cachedRejectApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<RefundMemeEmojiApplicationServiceV1>
      cachedRefundApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<SubmitMemeEmojiApplicationServiceV1>
      cachedSubmitApplicationService = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiPolicies> cachedMemeEmojiPolicies =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<ApproveMemeEmojiDraftPolicy> cachedApproveDraftPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<RejectMemeEmojiDraftPolicy> cachedRejectDraftPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<CreateMemeEmojiPolicy> cachedCreateMemeEmojiPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<ApproveMemeEmojiFinalByRequesterPolicy>
      cachedApproveFinalByRequesterPolicy = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<ApproveMemeEmojiFinalByAdminPolicy>
      cachedApproveFinalByAdminPolicy = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<RejectMemeEmojiFinalPolicy> cachedRejectFinalPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<GetMemeEmojiPolicy> cachedGetMemeEmojiPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<ModerateMemeEmojiDraftPolicy> cachedModerateMemeEmojiDraftPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<PatchMemeEmojiPolicy> cachedPatchMemeEmojiPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<SoftDeleteMemeEmojiPolicy> cachedSoftDeleteMemeEmojiPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<RefundMemeEmojiPolicy> cachedRefundMemeEmojiPolicy =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiQueryServiceV1> cachedQueryService =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiCommandServiceV1> cachedCommandService =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiTxnServiceV1> cachedTxnService =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiValidator> cachedValidator =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiAtomicRepositoryV1> cachedAtomicRepository =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiTxnRepositoryV1> cachedTxnRepository =
      new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<MemeEmojiNotificationOrchestrator>
      cachedNotificationOrchestrator = new LazyWiring<>(MemeEmojiWiring.class);
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(MemeEmojiWiring.class);

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty())
      throw new IllegalStateException("Missing required env: " + name);
    return value.trim();
  }

  private static String tableName() {
    return cachedMemeEmojisTableName.get(
        () -> requireNonBlank("MEME_EMOJIS_TABLE", MEME_EMOJIS_TABLE));
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  private static MemeEmojiValidator validator() {
    return cachedValidator.get(() -> new MemeEmojiValidator());
  }

  private static MemeEmojiPolicies memeEmojiPolicy() {
    return cachedMemeEmojiPolicies.get(
        () ->
            new MemeEmojiPoliciesImplV1(
                approveDraftPolicy(),
                rejectDraftPolicy(),
                createMemeEmojiPolicy(),
                approveFinalByRequesterPolicy(),
                approveFinalByAdminPolicy(),
                rejectFinalPolicy(),
                getMemeEmojiPolicy(),
                moderateMemeEmojiDraftPolicy(),
                patchMemeEmojiPolicy(),
                softDeleteMemeEmojiPolicy(),
                refundMemeEmojiPolicy()));
  }

  private static ApproveMemeEmojiDraftPolicy approveDraftPolicy() {
    return cachedApproveDraftPolicy.get(() -> new ApproveMemeEmojiDraftPolicyImplV1());
  }

  private static RejectMemeEmojiDraftPolicy rejectDraftPolicy() {
    return cachedRejectDraftPolicy.get(() -> new RejectMemeEmojiDraftPolicyImplV1());
  }

  private static CreateMemeEmojiPolicy createMemeEmojiPolicy() {
    return cachedCreateMemeEmojiPolicy.get(() -> new CreateMemeEmojiPolicyImplV1());
  }

  private static ApproveMemeEmojiFinalByRequesterPolicy approveFinalByRequesterPolicy() {
    return cachedApproveFinalByRequesterPolicy.get(
        () -> new ApproveMemeEmojiFinalByRequesterPolicyImplV1());
  }

  private static ApproveMemeEmojiFinalByAdminPolicy approveFinalByAdminPolicy() {
    return cachedApproveFinalByAdminPolicy.get(
        () -> new ApproveMemeEmojiFinalByAdminPolicyImplV1());
  }

  private static RejectMemeEmojiFinalPolicy rejectFinalPolicy() {
    return cachedRejectFinalPolicy.get(() -> new RejectMemeEmojiFinalPolicyImplV1());
  }

  private static GetMemeEmojiPolicy getMemeEmojiPolicy() {
    return cachedGetMemeEmojiPolicy.get(() -> new GetMemeEmojiPolicyImplV1());
  }

  private static ModerateMemeEmojiDraftPolicy moderateMemeEmojiDraftPolicy() {
    return cachedModerateMemeEmojiDraftPolicy.get(() -> new ModerateMemeEmojiDraftPolicyImplV1());
  }

  private static PatchMemeEmojiPolicy patchMemeEmojiPolicy() {
    return cachedPatchMemeEmojiPolicy.get(() -> new PatchMemeEmojiPolicyImplV1());
  }

  private static SoftDeleteMemeEmojiPolicy softDeleteMemeEmojiPolicy() {
    return cachedSoftDeleteMemeEmojiPolicy.get(() -> new SoftDeleteMemeEmojiPolicyImplV1());
  }

  private static RefundMemeEmojiPolicy refundMemeEmojiPolicy() {
    return cachedRefundMemeEmojiPolicy.get(() -> new RefundMemeEmojiPolicyImpl());
  }

  private static MemeEmojiQueryRepositoryV1 queryRepository() {
    return cachedQueryRepository.get(
        () ->
            new MemeEmojiQueryRepositoryImplV1(
                ddbClient(), tableName(), objectMapper(), validator()));
  }

  private static MemeEmojiAtomicRepositoryV1 atomicRepository() {
    return cachedAtomicRepository.get(
        () -> new MemeEmojiAtomicRepositoryImplV1(ddbClient(), tableName(), validator()));
  }

  private static MemeEmojiTxnRepositoryV1 txnRepository() {
    return cachedTxnRepository.get(
        () ->
            new MemeEmojiTxnRepositoryImplV1(
                ddbClient(),
                tableName(),
                requireNonBlank("COMMERCE_CATALOG_OUTBOX_TABLE", COMMERCE_CATALOG_OUTBOX_TABLE),
                validator()));
  }

  private static MemeEmojiQueryServiceV1 queryService() {
    return cachedQueryService.get(() -> new MemeEmojiQueryServiceImplV1(queryRepository()));
  }

  private static MemeEmojiCommandServiceV1 commandService() {
    return cachedCommandService.get(
        () ->
            new MemeEmojiCommandServiceImplV1(
                clock(), new MemeEmojiFactory(), atomicRepository(), txnRepository()));
  }

  private static MemeEmojiTxnServiceV1 txnService() {
    return cachedTxnService.get(() -> new MemeEmojiTxnServiceImplV1(clock(), txnRepository()));
  }

  private static MemeEmojiNotificationOrchestrator notificationOrchestrator(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    return cachedNotificationOrchestrator.get(
        () ->
            new MemeEmojiNotificationOrchestrator(
                userQueryOutboundPort, notificationCommandOutboundPort));
  }

  private static SubmitMemeEmojiApplicationServiceV1 submitApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    return cachedSubmitApplicationService.get(
        () ->
            new SubmitMemeEmojiApplicationServiceImplV1(
                queryService(),
                commandService(),
                memeEmojiPolicy(),
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                fileOutboundPort,
                notificationOrchestrator(userQueryOutboundPort, notificationCommandOutboundPort)));
  }

  private static ApproveMemeEmojiApplicationServiceV1 approveApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    return cachedApproveApplicationService.get(
        () ->
            new ApproveMemeEmojiApplicationServiceImplV1(
                queryService(),
                commandService(),
                txnService(),
                memeEmojiPolicy(),
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                notificationOrchestrator(userQueryOutboundPort, notificationCommandOutboundPort),
                commerceCatalogOutboxOutboundPort));
  }

  private static RejectMemeEmojiApplicationServiceV1 rejectApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    return cachedRejectApplicationService.get(
        () ->
            new RejectMemeEmojiApplicationServiceImplV1(
                queryService(),
                txnService(),
                memeEmojiPolicy(),
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                notificationOrchestrator(userQueryOutboundPort, notificationCommandOutboundPort),
                commerceCatalogOutboxOutboundPort));
  }

  private static PatchMemeEmojiApplicationServiceV1 patchApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    return cachedPatchApplicationService.get(
        () ->
            new PatchMemeEmojiApplicationServiceImplV1(
                queryService(),
                commandService(),
                memeEmojiPolicy(),
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                fileOutboundPort,
                commerceCatalogOutboxOutboundPort));
  }

  private static GetMemeEmojiApplicationServiceV1 getApplicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    return cachedGetApplicationService.get(
        () ->
            new GetMemeEmojiApplicationServiceImplV1(
                queryService(),
                memeEmojiPolicy(),
                memeQueryOutboundPort,
                emojiQueryOutboundPort,
                userQueryOutboundPort,
                CommerceMetricExportWiring.commandOutboundPort()));
  }

  private static DeleteMemeEmojiApplicationServiceV1 deleteApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    return cachedDeleteApplicationService.get(
        () ->
            new DeleteMemeEmojiApplicationServiceImplV1(
                queryService(), commandService(), memeEmojiPolicy(), userQueryOutboundPort));
  }

  private static RefundMemeEmojiApplicationServiceV1 refundApplicationService(
      PaymentOutboundPortV1 paymentOutboundPort) {
    return cachedRefundApplicationService.get(
        () ->
            new RefundMemeEmojiApplicationServiceImplV1(
                queryService(), commandService(), memeEmojiPolicy(), paymentOutboundPort));
  }

  public static MemeEmojiApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new MemeEmojiApplicationServiceImplV1(
              approveApplicationService(
                  MemeWiring.queryOutboundPort(),
                  EmojiExportWiring.queryOutboundPort(),
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  NotificationWiring.commandOutboundPort(dynamoDbClient),
                  CommerceCatalogOutboxWiring.outboundPort()),
              deleteApplicationService(UserExportWiring.useOutboundPort(dynamoDbClient)),
              getApplicationService(
                  MemeWiring.queryOutboundPort(),
                  EmojiExportWiring.queryOutboundPort(),
                  UserExportWiring.useOutboundPort(dynamoDbClient)),
              patchApplicationService(
                  MemeWiring.queryOutboundPort(),
                  EmojiExportWiring.queryOutboundPort(),
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  FileExportWiring.outboundPort(),
                  CommerceCatalogOutboxWiring.outboundPort()),
              rejectApplicationService(
                  MemeWiring.queryOutboundPort(),
                  EmojiExportWiring.queryOutboundPort(),
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  NotificationWiring.commandOutboundPort(dynamoDbClient),
                  CommerceCatalogOutboxWiring.outboundPort()),
              submitApplicationService(
                  MemeWiring.queryOutboundPort(),
                  EmojiExportWiring.queryOutboundPort(),
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  FileExportWiring.outboundPort(),
                  NotificationWiring.commandOutboundPort(dynamoDbClient)),
              refundApplicationService(PaymentExportWiring.paymentOutboundPort()));
        });
  }

  public static ApproveMemeEmojiApplicationServiceV1 approveApplicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return approveApplicationService(
        MemeWiring.queryOutboundPort(),
        EmojiExportWiring.queryOutboundPort(),
        UserExportWiring.useOutboundPort(dynamoDbClient),
        NotificationWiring.commandOutboundPort(dynamoDbClient),
        CommerceCatalogOutboxWiring.outboundPort());
  }

  public static CreateMemeEmojiApplicationServiceV1 createDraftApplicationService() {
    return cachedCreateDraftApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CreateMemeEmojiApplicationServiceImplV1(
              commandService(),
              CommerceCatalogExportWiring.outboundPort(dynamoDbClient),
              CommerceCatalogOutboxWiring.outboundPort(),
              MemeWiring.queryOutboundPort(),
              EmojiExportWiring.queryOutboundPort(dynamoDbClient),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              notificationOrchestrator(
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  NotificationWiring.commandOutboundPort(dynamoDbClient)),
              ProfanityFilter.defaultFilter(),
              SettlementWiring.consentOutboundPort());
        });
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
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
}

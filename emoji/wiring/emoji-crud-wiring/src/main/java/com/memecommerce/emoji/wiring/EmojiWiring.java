package com.memecommerce.emoji.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.wiring.CommerceCatalogOutboxWiring;
import com.memecommerce.emoji.app.DeleteEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.EmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.PatchEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.RefundEmojiApplicationServiceImplV1;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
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
import com.memecommerce.emoji.infra.ddb.repository.EmojiPackLookupDdbAdapterV1;
import com.memecommerce.emoji.infra.repository.EmojiTxnRepositoryImplV1;
import com.memecommerce.emoji.infra.service.EmojiCrudPackReaderImplV1;
import com.memecommerce.emoji.infra.service.EmojiTxnServiceImplV1;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.app.DeleteEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.PatchEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.app.RefundEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiCrudPackReaderV1;
import com.memecommerce.emoji.port.service.EmojiTxnServiceV1;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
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
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiWiring {
  private EmojiWiring() {}

  private static final String EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("EMOJIS_TABLE"))
          .orElse("memeowhub-emojis");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-catalog-outbox");

  private static final LazyWiring<EmojiFactory> cachedFactory = new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<EmojiValidator> cachedValidator =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<EmojiTxnServiceV1> cachedCommandService =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<EmojiApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<PatchEmojiApplicationServiceV1> cachedPatchApplicationService =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<DeleteEmojiApplicationServiceV1> cachedDeleteApplicationService =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<RefundEmojiApplicationServiceV1> cachedRefundApplicationService =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<PatchEmojiPolicy> cachedPatchEmojiPolicy =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<PatchEmojiImagePolicy> cachedPatchEmojiImagePolicy =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<ApproveEmojiPolicy> cachedApproveEmojiPolicy =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<SoftDeleteEmojiPolicy> cachedSoftDeleteEmojiPolicy =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<ReplacePrimaryEmojiImagePolicy>
      cachedReplacePrimaryEmojiImagePolicy = new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<RefundEmojiPolicy> cachedRefundEmojiPolicy =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<EmojiPolicies> cachedPolicies =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(EmojiWiring.class);
  private static final LazyWiring<EmojiTxnRepositoryImplV1> cachedTxnRepository =
      new LazyWiring<>(EmojiWiring.class);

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

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static EmojiFactory factory() {
    return cachedFactory.get(() -> new EmojiFactory());
  }

  private static EmojiValidator validator() {
    return cachedValidator.get(() -> new EmojiValidator());
  }

  private static EmojiTxnRepositoryImplV1 txnRepository() {
    return cachedTxnRepository.get(
        () ->
            new EmojiTxnRepositoryImplV1(
                EMOJIS_TABLE, COMMERCE_CATALOG_OUTBOX_TABLE, ddbClient(), validator()));
  }

  static EmojiCrudPackReaderV1 packReader() {
    return new EmojiCrudPackReaderImplV1(new EmojiPackLookupDdbAdapterV1(EMOJIS_TABLE, ddbClient()));
  }

  private static EmojiTxnServiceV1 commandService() {
    return cachedCommandService.get(
        () -> new EmojiTxnServiceImplV1(clock(), factory(), txnRepository()));
  }

  private static PatchEmojiPolicy patchEmojiPolicy() {
    return cachedPatchEmojiPolicy.get(() -> new PatchEmojiPolicyImplV1());
  }

  private static PatchEmojiImagePolicy patchEmojiImagePolicy() {
    return cachedPatchEmojiImagePolicy.get(() -> new PatchEmojiImagePolicyImplV1());
  }

  private static ApproveEmojiPolicy approveEmojiPolicy() {
    return cachedApproveEmojiPolicy.get(() -> new ApproveEmojiPolicyImplV1());
  }

  private static SoftDeleteEmojiPolicy softDeleteEmojiPolicy() {
    return cachedSoftDeleteEmojiPolicy.get(() -> new SoftDeleteEmojiPolicyImplV1());
  }

  private static ReplacePrimaryEmojiImagePolicy replacePrimaryEmojiImagePolicy() {
    return cachedReplacePrimaryEmojiImagePolicy.get(
        () -> new ReplacePrimaryEmojiImagePolicyImplV1());
  }

  private static RefundEmojiPolicy refundEmojiPolicy() {
    return cachedRefundEmojiPolicy.get(() -> new RefundEmojiPolicyImplV1());
  }

  private static EmojiPolicies policies() {
    return cachedPolicies.get(
        () ->
            new EmojiPolicies(
                patchEmojiPolicy(),
                patchEmojiImagePolicy(),
                approveEmojiPolicy(),
                softDeleteEmojiPolicy(),
                replacePrimaryEmojiImagePolicy(),
                refundEmojiPolicy()));
  }

  private static PatchEmojiApplicationServiceV1 patchApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    return cachedPatchApplicationService.get(
        () ->
            new PatchEmojiApplicationServiceImplV1(
                commerceCatalogOutboxOutboundPort,
                clock(),
                policies(),
                userQueryOutboundPort,
                fileOutboundPort,
                packReader(),
                commandService(),
                notificationCommandOutboundPort));
  }

  private static DeleteEmojiApplicationServiceV1 deleteApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    return cachedDeleteApplicationService.get(
        () ->
            new DeleteEmojiApplicationServiceImplV1(
                policies(),
                packReader(),
                commandService(),
                userQueryOutboundPort,
                commerceCatalogOutboxOutboundPort));
  }

  private static RefundEmojiApplicationServiceV1 refundApplicationService(
      PaymentOutboundPortV1 paymentOutboundPort) {
    return cachedRefundApplicationService.get(
        () ->
            new RefundEmojiApplicationServiceImplV1(
                packReader(), commandService(), policies(), paymentOutboundPort));
  }

  public static EmojiApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          UserQueryOutboundPortV1 userQueryOutboundPort =
              UserExportWiring.useOutboundPort(ddbClient());
          FileOutboundPortV1 fileOutboundPort = FileExportWiring.outboundPort();
          CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort =
              CommerceCatalogOutboxWiring.outboundPort();
          NotificationCommandOutboundPortV1 notificationCommandOutboundPort = null;
          PaymentOutboundPortV1 paymentOutboundPort =
              PaymentExportWiring.paymentOutboundPort(ddbClient());

          return new EmojiApplicationServiceImplV1(
              patchApplicationService(
                  userQueryOutboundPort,
                  fileOutboundPort,
                  notificationCommandOutboundPort,
                  commerceCatalogOutboxOutboundPort),
              deleteApplicationService(userQueryOutboundPort, commerceCatalogOutboxOutboundPort),
              refundApplicationService(paymentOutboundPort));
        });
  }
}

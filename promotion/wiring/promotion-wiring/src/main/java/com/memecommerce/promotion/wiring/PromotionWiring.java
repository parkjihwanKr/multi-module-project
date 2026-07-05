package com.memecommerce.promotion.wiring;

import com.memecommerce.promotion.app.ApplyPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.DeletePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.PatchPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.RejectPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.policy.PromotionPoliciesImplV1;
import com.memecommerce.promotion.app.policy.apply.ApplyPromotionPolicy;
import com.memecommerce.promotion.app.policy.apply.ApplyPromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.harddelete.HardDeletePromotionPolicy;
import com.memecommerce.promotion.app.policy.harddelete.HardDeletePromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.processschedule.ProcessPromotionSchedulePolicy;
import com.memecommerce.promotion.app.policy.processschedule.ProcessPromotionSchedulePolicyImplV1;
import com.memecommerce.promotion.app.policy.registrationperiod.PromotionRegistrationPeriodPolicy;
import com.memecommerce.promotion.app.policy.registrationperiod.PromotionRegistrationPeriodPolicyImplV1;
import com.memecommerce.promotion.app.policy.reject.RejectPromotionPolicy;
import com.memecommerce.promotion.app.policy.reject.RejectPromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.softdelete.SoftDeleteOrRestorePromotionPolicy;
import com.memecommerce.promotion.app.policy.softdelete.SoftDeleteOrRestorePromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.ApplyPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.RejectPromotionApplicationServiceV1;
import com.memecommerce.promotion.infra.repository.PromotionTxnRepositoryImplV1;
import com.memecommerce.promotion.infra.service.PromotionCommandServiceImplV1;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class PromotionWiring {
  private PromotionWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static volatile PromotionValidator cachedValidator;
  private static volatile PromotionTxnRepositoryImplV1 cachedTxnRepository;
  private static volatile PromotionCommandServiceV1 cachedCommandService;
  private static volatile RejectPromotionPolicy cachedRejectPolicy;
  private static volatile ApplyPromotionPolicy cachedApplyPolicy;
  private static volatile SoftDeleteOrRestorePromotionPolicy cachedSoftDeleteOrRestorePolicy;
  private static volatile HardDeletePromotionPolicy cachedHardDeletePolicy;
  private static volatile PromotionRegistrationPeriodPolicy cachedRegistrationPeriodPolicy;
  private static volatile ProcessPromotionSchedulePolicy cachedProcessPromotionSchedulePolicy;
  private static volatile PromotionPolicies cachedPolicies;
  private static volatile DeletePromotionApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile PatchPromotionApplicationServiceV1 cachedPatchApplicationService;
  private static volatile RejectPromotionApplicationServiceV1 cachedRejectApplicationService;
  private static volatile ApplyPromotionApplicationServiceV1 cachedApplyApplicationService;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PromotionValidator validator() {
    PromotionValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new PromotionValidator();
      return cachedValidator;
    }
  }

  private static PromotionTxnRepositoryImplV1 txnRepository() {
    PromotionTxnRepositoryImplV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedTxnRepository != null) return cachedTxnRepository;
      cachedTxnRepository = new PromotionTxnRepositoryImplV1(PROMOTION_TABLE, ddbClient(), validator());
      return cachedTxnRepository;
    }
  }

  private static PromotionCommandServiceV1 commandService() {
    PromotionCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService =
          new PromotionCommandServiceImplV1(clock(), txnRepository());
      return cachedCommandService;
    }
  }

  private static RejectPromotionPolicy rejectPolicy() {
    RejectPromotionPolicy local = cachedRejectPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRejectPolicy != null) return cachedRejectPolicy;
      cachedRejectPolicy = new RejectPromotionPolicyImplV1();
      return cachedRejectPolicy;
    }
  }

  private static ApplyPromotionPolicy applyPolicy() {
    ApplyPromotionPolicy local = cachedApplyPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedApplyPolicy != null) return cachedApplyPolicy;
      cachedApplyPolicy = new ApplyPromotionPolicyImplV1();
      return cachedApplyPolicy;
    }
  }

  private static SoftDeleteOrRestorePromotionPolicy softDeleteOrRestorePolicy() {
    SoftDeleteOrRestorePromotionPolicy local = cachedSoftDeleteOrRestorePolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedSoftDeleteOrRestorePolicy != null) return cachedSoftDeleteOrRestorePolicy;
      cachedSoftDeleteOrRestorePolicy = new SoftDeleteOrRestorePromotionPolicyImplV1();
      return cachedSoftDeleteOrRestorePolicy;
    }
  }

  private static HardDeletePromotionPolicy hardDeletePolicy() {
    HardDeletePromotionPolicy local = cachedHardDeletePolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedHardDeletePolicy != null) return cachedHardDeletePolicy;
      cachedHardDeletePolicy = new HardDeletePromotionPolicyImplV1();
      return cachedHardDeletePolicy;
    }
  }

  private static PromotionRegistrationPeriodPolicy registrationPeriodPolicy() {
    PromotionRegistrationPeriodPolicy local = cachedRegistrationPeriodPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRegistrationPeriodPolicy != null) return cachedRegistrationPeriodPolicy;
      cachedRegistrationPeriodPolicy = new PromotionRegistrationPeriodPolicyImplV1(clock());
      return cachedRegistrationPeriodPolicy;
    }
  }

  private static ProcessPromotionSchedulePolicy processPromotionSchedulePolicy() {
    ProcessPromotionSchedulePolicy local = cachedProcessPromotionSchedulePolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedProcessPromotionSchedulePolicy != null) return cachedProcessPromotionSchedulePolicy;
      cachedProcessPromotionSchedulePolicy = new ProcessPromotionSchedulePolicyImplV1();
      return cachedProcessPromotionSchedulePolicy;
    }
  }

  private static PromotionPolicies policies() {
    PromotionPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedPolicies != null) return cachedPolicies;
      cachedPolicies =
          new PromotionPoliciesImplV1(
              rejectPolicy(),
              applyPolicy(),
              softDeleteOrRestorePolicy(),
              hardDeletePolicy(),
              registrationPeriodPolicy(),
              processPromotionSchedulePolicy());
      return cachedPolicies;
    }
  }

  public static DeletePromotionApplicationServiceV1 deleteApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    DeletePromotionApplicationServiceV1 local = cachedDeleteApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDeleteApplicationService != null) return cachedDeleteApplicationService;
      cachedDeleteApplicationService =
          new DeletePromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(),
              commandService(),
              policies(),
              userQueryOutboundPort);
      return cachedDeleteApplicationService;
    }
  }

  public static DeletePromotionApplicationServiceV1 deleteApplicationService() {
    return deleteApplicationService(UserExportWiring.useOutboundPort());
  }

  public static PatchPromotionApplicationServiceV1 patchApplicationService() {
    PatchPromotionApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedPatchApplicationService != null) return cachedPatchApplicationService;
      cachedPatchApplicationService =
          new PatchPromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(),
              commandService());
      return cachedPatchApplicationService;
    }
  }

  public static RejectPromotionApplicationServiceV1 rejectApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    RejectPromotionApplicationServiceV1 local = cachedRejectApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRejectApplicationService != null) return cachedRejectApplicationService;
      cachedRejectApplicationService =
          new RejectPromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(),
              commandService(),
              policies(),
              userQueryOutboundPort);
      return cachedRejectApplicationService;
    }
  }

  public static RejectPromotionApplicationServiceV1 rejectApplicationService() {
    return rejectApplicationService(UserExportWiring.useOutboundPort());
  }

  public static ApplyPromotionApplicationServiceV1 applyApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    ApplyPromotionApplicationServiceV1 local = cachedApplyApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedApplyApplicationService != null) return cachedApplyApplicationService;
      cachedApplyApplicationService =
          new ApplyPromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(),
              commandService(),
              policies(),
              userQueryOutboundPort);
      return cachedApplyApplicationService;
    }
  }

  public static ApplyPromotionApplicationServiceV1 applyApplicationService() {
    return applyApplicationService(UserExportWiring.useOutboundPort());
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(
                    Region.of(
                        Optional.ofNullable(System.getenv("AWS_REGION"))
                            .orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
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

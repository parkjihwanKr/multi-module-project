package com.memecommerce.promotion.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.app.ApprovePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.DeletePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.PatchPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.policy.PromotionPoliciesImplV1;
import com.memecommerce.promotion.app.policy.apply.ApprovePromotionPolicy;
import com.memecommerce.promotion.app.policy.apply.ApprovePromotionPolicyImplV1;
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
import com.memecommerce.promotion.contract.app.ApprovePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.infra.repository.PromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.infra.service.PromotionCommandServiceImplV1;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class PromotionWiring {
  private PromotionWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE")).orElse("memeowhub-promotions");
  private static final LazyWiring<PromotionValidator> cachedValidator =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<PromotionTxnDdbAdapterV1> cachedTxnRepository =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<PromotionCommandServiceV1> cachedCommandService =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<RejectPromotionPolicy> cachedRejectPolicy =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<ApprovePromotionPolicy> cachedApplyPolicy =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<SoftDeleteOrRestorePromotionPolicy>
      cachedSoftDeleteOrRestorePolicy = new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<HardDeletePromotionPolicy> cachedHardDeletePolicy =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<PromotionRegistrationPeriodPolicy>
      cachedRegistrationPeriodPolicy = new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<ProcessPromotionSchedulePolicy>
      cachedProcessPromotionSchedulePolicy = new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<PromotionPolicies> cachedPolicies =
      new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<DeletePromotionApplicationServiceV1>
      cachedDeleteApplicationService = new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<PatchPromotionApplicationServiceV1>
      cachedPatchApplicationService = new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<ApprovePromotionApplicationServiceV1>
      cachedApplyApplicationService = new LazyWiring<>(PromotionWiring.class);
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PromotionWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PromotionValidator validator() {
    return cachedValidator.get(() -> new PromotionValidator());
  }

  private static PromotionTxnDdbAdapterV1 txnRepository(DynamoDbClient dynamoDbClient) {
    return cachedTxnRepository.get(
        () -> new PromotionTxnDdbAdapterV1(PROMOTION_TABLE, dynamoDbClient, validator()));
  }

  private static PromotionCommandServiceV1 commandService(DynamoDbClient dynamoDbClient) {
    return cachedCommandService.get(
        () -> new PromotionCommandServiceImplV1(clock(), txnRepository(dynamoDbClient)));
  }

  private static RejectPromotionPolicy rejectPolicy() {
    return cachedRejectPolicy.get(() -> new RejectPromotionPolicyImplV1());
  }

  private static ApprovePromotionPolicy applyPolicy() {
    return cachedApplyPolicy.get(() -> new ApprovePromotionPolicyImplV1());
  }

  private static SoftDeleteOrRestorePromotionPolicy softDeleteOrRestorePolicy() {
    return cachedSoftDeleteOrRestorePolicy.get(
        () -> new SoftDeleteOrRestorePromotionPolicyImplV1());
  }

  private static HardDeletePromotionPolicy hardDeletePolicy() {
    return cachedHardDeletePolicy.get(() -> new HardDeletePromotionPolicyImplV1());
  }

  private static PromotionRegistrationPeriodPolicy registrationPeriodPolicy() {
    return cachedRegistrationPeriodPolicy.get(
        () -> new PromotionRegistrationPeriodPolicyImplV1(clock()));
  }

  private static ProcessPromotionSchedulePolicy processPromotionSchedulePolicy() {
    return cachedProcessPromotionSchedulePolicy.get(
        () -> new ProcessPromotionSchedulePolicyImplV1());
  }

  private static PromotionPolicies policies() {
    return cachedPolicies.get(
        () ->
            new PromotionPoliciesImplV1(
                rejectPolicy(),
                applyPolicy(),
                softDeleteOrRestorePolicy(),
                hardDeletePolicy(),
                registrationPeriodPolicy(),
                processPromotionSchedulePolicy()));
  }

  public static DeletePromotionApplicationServiceV1 deleteApplicationService() {
    return cachedDeleteApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new DeletePromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              commandService(dynamoDbClient),
              policies());
        });
  }

  public static PatchPromotionApplicationServiceV1 patchApplicationService() {
    return cachedPatchApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new PatchPromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              commandService(dynamoDbClient));
        });
  }

  public static ApprovePromotionApplicationServiceV1 approveApplicationService() {
    return cachedApplyApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ApprovePromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              commandService(dynamoDbClient),
              policies());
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
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }
}

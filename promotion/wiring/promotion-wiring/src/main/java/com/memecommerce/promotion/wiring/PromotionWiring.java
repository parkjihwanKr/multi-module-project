package com.memecommerce.promotion.wiring;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.app.ApplyPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.ConfirmPromotionPaymentApplicationServiceImplV1;
import com.memecommerce.promotion.app.DeletePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.GetPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.PatchPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.ProcessDailyPromotionPerformanceApplicationServiceImplV1;
import com.memecommerce.promotion.app.ProcessPromotionScheduleApplicationServiceImplV1;
import com.memecommerce.promotion.app.PromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.PromotionCompensateApplicationServiceImplV1;
import com.memecommerce.promotion.app.PromotionRetentionApplicationServiceImplV1;
import com.memecommerce.promotion.app.RefundPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.RegisterPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.RejectPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.policy.PromotionPoliciesImplV1;
import com.memecommerce.promotion.app.policy.apply.ApplyPromotionPolicy;
import com.memecommerce.promotion.app.policy.apply.ApplyPromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.confirm.ConfirmPromotionPaymentPolicy;
import com.memecommerce.promotion.app.policy.confirm.ConfirmPromotionPaymentPolicyImplV1;
import com.memecommerce.promotion.app.policy.harddelete.HardDeletePromotionPolicy;
import com.memecommerce.promotion.app.policy.harddelete.HardDeletePromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.patch.PatchPromotionPolicy;
import com.memecommerce.promotion.app.policy.patch.PatchPromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.processschedule.ProcessPromotionSchedulePolicy;
import com.memecommerce.promotion.app.policy.processschedule.ProcessPromotionSchedulePolicyImplV1;
import com.memecommerce.promotion.app.policy.register.RegisterPromotionPolicy;
import com.memecommerce.promotion.app.policy.register.RegisterPromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.registrationperiod.PromotionRegistrationPeriodPolicy;
import com.memecommerce.promotion.app.policy.registrationperiod.PromotionRegistrationPeriodPolicyImplV1;
import com.memecommerce.promotion.app.policy.reject.RejectPromotionPolicy;
import com.memecommerce.promotion.app.policy.reject.RejectPromotionPolicyImplV1;
import com.memecommerce.promotion.app.policy.softdelete.SoftDeleteOrRestorePromotionPolicy;
import com.memecommerce.promotion.app.policy.softdelete.SoftDeleteOrRestorePromotionPolicyImplV1;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.factory.DailyPromotionPerformanceFactory;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.export.PromotionQueryOutboundPortImplV1;
import com.memecommerce.promotion.infra.repository.DailyPromotionPerformanceAtomicRepositoryImplV1;
import com.memecommerce.promotion.infra.repository.DailyPromotionPerformanceQueryRepositoryImplV1;
import com.memecommerce.promotion.infra.repository.PromotionAtomicRepositoryImplV1;
import com.memecommerce.promotion.infra.repository.PromotionQueryRepositoryImplV1;
import com.memecommerce.promotion.infra.repository.PromotionTxnRepositoryImplV1;
import com.memecommerce.promotion.infra.service.DailyPromotionPerformanceCommandServiceImplV1;
import com.memecommerce.promotion.infra.service.DailyPromotionPerformanceQueryServiceImplV1;
import com.memecommerce.promotion.infra.service.PromotionCommandServiceImplV1;
import com.memecommerce.promotion.infra.service.PromotionQueryServiceImplV1;
import com.memecommerce.promotion.infra.service.PromotionSchedulerServiceImplV1;
import com.memecommerce.promotion.infra.validator.DailyPromotionPerformanceValidator;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.app.ApplyPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.ConfirmPromotionPaymentApplicationServiceV1;
import com.memecommerce.promotion.port.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.ProcessDailyPromotionPerformanceApplicationServiceV1;
import com.memecommerce.promotion.port.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.RejectPromotionApplicationServiceV1;
import com.memecommerce.promotion.port.export.PromotionQueryOutboundPortV1;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceAtomicRepositoryV1;
import com.memecommerce.promotion.port.repository.DailyPromotionPerformanceQueryRepositoryV1;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.repository.PromotionTxnRepositoryV1;
import com.memecommerce.promotion.port.service.DailyPromotionPerformanceCommandServiceV1;
import com.memecommerce.promotion.port.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.service.PromotionSchedulerServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class PromotionWiring {
  private PromotionWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static final String DAILY_PROMOTION_PERFORMANCE_TABLE =
      Optional.ofNullable(System.getenv("DAILY_PROMOTION_PERFORMANCE_TABLE"))
          .orElse("memeowhub-daily-promotion-performances");

  private static volatile PromotionFactory cachedFactory;
  private static volatile DailyPromotionPerformanceFactory cachedDailyPerformanceFactory;
  private static volatile PromotionValidator cachedValidator;
  private static volatile DailyPromotionPerformanceValidator cachedDailyPerformanceValidator;
  private static volatile PromotionAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile PromotionQueryRepositoryV1 cachedQueryRepository;
  private static volatile PromotionTxnRepositoryV1 cachedTxnRepository;
  private static volatile DailyPromotionPerformanceAtomicRepositoryV1
      cachedDailyPerformanceAtomicRepository;
  private static volatile DailyPromotionPerformanceQueryRepositoryV1
      cachedDailyPerformanceQueryRepository;
  private static volatile PromotionCommandServiceV1 cachedCommandService;
  private static volatile PromotionQueryServiceV1 cachedQueryService;
  private static volatile DailyPromotionPerformanceCommandServiceV1
      cachedDailyPerformanceCommandService;
  private static volatile DailyPromotionPerformanceQueryServiceV1 cachedDailyPerformanceQueryService;
  private static volatile RegisterPromotionPolicy cachedRegistrationPolicy;
  private static volatile PatchPromotionPolicy cachedPatchPolicy;
  private static volatile RejectPromotionPolicy cachedRejectPolicy;
  private static volatile ApplyPromotionPolicy cachedApplyPolicy;
  private static volatile ConfirmPromotionPaymentPolicy cachedConfirmPaymentPolicy;
  private static volatile SoftDeleteOrRestorePromotionPolicy cachedSoftDeleteOrRestorePolicy;
  private static volatile HardDeletePromotionPolicy cachedHardDeletePolicy;
  private static volatile PromotionRegistrationPeriodPolicy cachedRegistrationPeriodPolicy;
  private static volatile ProcessPromotionSchedulePolicy cachedProcessPromotionSchedulePolicy;
  private static volatile PromotionPolicies cachedPolicies;
  private static volatile PromotionCompensateApplicationServiceV1 cachedCompensateApplicationService;
  private static volatile GetPromotionApplicationServiceV1 cachedGetApplicationService;
  private static volatile DeletePromotionApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile RegisterPromotionApplicationServiceV1 cachedRegisterApplicationService;
  private static volatile ConfirmPromotionPaymentApplicationServiceV1
      cachedConfirmPaymentApplicationService;
  private static volatile PatchPromotionApplicationServiceV1 cachedPatchApplicationService;
  private static volatile RejectPromotionApplicationServiceV1 cachedRejectApplicationService;
  private static volatile RefundPromotionApplicationServiceV1 cachedRefundApplicationService;
  private static volatile ApplyPromotionApplicationServiceV1 cachedApplyApplicationService;
  private static volatile PromotionApplicationServiceV1 cachedApplicationService;
  private static volatile ProcessPromotionScheduleApplicationServiceV1 cachedScheduleApplicationService;
  private static volatile ProcessDailyPromotionPerformanceApplicationServiceV1
      cachedDailyPerformanceApplicationService;
  private static volatile PromotionSchedulerServiceV1 cachedSchedulerService;
  private static volatile PromotionQueryOutboundPortV1 cachedQueryOutboundPort;

  private static DynamoDbClient ddb() { return AwsClients.DDB; }
  private static Clock clock() { return PlatformClocks.utc(); }

  private static PromotionSchedulerServiceV1 schedulerService() {
    PromotionSchedulerServiceV1 local = cachedSchedulerService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedSchedulerService != null) return cachedSchedulerService;
      cachedSchedulerService =
          new PromotionSchedulerServiceImplV1(
              SchedulerClients.scheduler(),
              requireEnv("PROMOTION_SCHEDULE_TARGET_LAMBDA_ARN"),
              requireEnv("PROMOTION_SCHEDULER_ROLE_ARN"));
      return cachedSchedulerService;
    }
  }

  private static String requireEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value;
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

  private static DailyPromotionPerformanceValidator dailyPerformanceValidator() {
    DailyPromotionPerformanceValidator local = cachedDailyPerformanceValidator;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceValidator != null) return cachedDailyPerformanceValidator;
      cachedDailyPerformanceValidator = new DailyPromotionPerformanceValidator();
      return cachedDailyPerformanceValidator;
    }
  }

  private static PromotionFactory factory() {
    PromotionFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedFactory != null) return cachedFactory;
      cachedFactory = new PromotionFactory();
      return cachedFactory;
    }
  }

  private static DailyPromotionPerformanceFactory dailyPerformanceFactory() {
    DailyPromotionPerformanceFactory local = cachedDailyPerformanceFactory;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceFactory != null) return cachedDailyPerformanceFactory;
      cachedDailyPerformanceFactory = new DailyPromotionPerformanceFactory();
      return cachedDailyPerformanceFactory;
    }
  }

  public static PromotionAtomicRepositoryV1 atomicRepository() {
    PromotionAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedAtomicRepository != null) return cachedAtomicRepository;
      cachedAtomicRepository =
          new PromotionAtomicRepositoryImplV1(PROMOTION_TABLE, ddb(), validator());
      return cachedAtomicRepository;
    }
  }

  public static PromotionQueryRepositoryV1 queryRepository() {
    PromotionQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedQueryRepository != null) return cachedQueryRepository;
      cachedQueryRepository = new PromotionQueryRepositoryImplV1(PROMOTION_TABLE, ddb(), validator());
      return cachedQueryRepository;
    }
  }

  public static PromotionTxnRepositoryV1 txnRepository() {
    PromotionTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedTxnRepository != null) return cachedTxnRepository;
      cachedTxnRepository = new PromotionTxnRepositoryImplV1(PROMOTION_TABLE, ddb(), validator());
      return cachedTxnRepository;
    }
  }

  private static DailyPromotionPerformanceAtomicRepositoryV1 dailyPerformanceAtomicRepository() {
    DailyPromotionPerformanceAtomicRepositoryV1 local = cachedDailyPerformanceAtomicRepository;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceAtomicRepository != null) {
        return cachedDailyPerformanceAtomicRepository;
      }
      cachedDailyPerformanceAtomicRepository =
          new DailyPromotionPerformanceAtomicRepositoryImplV1(
              DAILY_PROMOTION_PERFORMANCE_TABLE, ddb(), dailyPerformanceValidator());
      return cachedDailyPerformanceAtomicRepository;
    }
  }

  private static DailyPromotionPerformanceQueryRepositoryV1 dailyPerformanceQueryRepository() {
    DailyPromotionPerformanceQueryRepositoryV1 local = cachedDailyPerformanceQueryRepository;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceQueryRepository != null) {
        return cachedDailyPerformanceQueryRepository;
      }
      cachedDailyPerformanceQueryRepository =
          new DailyPromotionPerformanceQueryRepositoryImplV1(
              DAILY_PROMOTION_PERFORMANCE_TABLE, ddb(), dailyPerformanceValidator());
      return cachedDailyPerformanceQueryRepository;
    }
  }

  public static PromotionCommandServiceV1 commandService() {
    PromotionCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService =
          new PromotionCommandServiceImplV1(clock(), factory(), atomicRepository(), txnRepository());
      return cachedCommandService;
    }
  }

  public static PromotionQueryServiceV1 queryService() {
    PromotionQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;
      cachedQueryService = new PromotionQueryServiceImplV1(queryRepository());
      return cachedQueryService;
    }
  }

  private static DailyPromotionPerformanceCommandServiceV1 dailyPerformanceCommandService() {
    DailyPromotionPerformanceCommandServiceV1 local = cachedDailyPerformanceCommandService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceCommandService != null) {
        return cachedDailyPerformanceCommandService;
      }
      cachedDailyPerformanceCommandService =
          new DailyPromotionPerformanceCommandServiceImplV1(
              dailyPerformanceFactory(), dailyPerformanceAtomicRepository());
      return cachedDailyPerformanceCommandService;
    }
  }

  private static DailyPromotionPerformanceQueryServiceV1 dailyPerformanceQueryService() {
    DailyPromotionPerformanceQueryServiceV1 local = cachedDailyPerformanceQueryService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceQueryService != null) {
        return cachedDailyPerformanceQueryService;
      }
      cachedDailyPerformanceQueryService =
          new DailyPromotionPerformanceQueryServiceImplV1(dailyPerformanceQueryRepository());
      return cachedDailyPerformanceQueryService;
    }
  }

  private static RegisterPromotionPolicy registrationPolicy() {
    RegisterPromotionPolicy local = cachedRegistrationPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRegistrationPolicy != null) return cachedRegistrationPolicy;
      cachedRegistrationPolicy = new RegisterPromotionPolicyImplV1();
      return cachedRegistrationPolicy;
    }
  }

  private static PatchPromotionPolicy patchPolicy() {
    PatchPromotionPolicy local = cachedPatchPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedPatchPolicy != null) return cachedPatchPolicy;
      cachedPatchPolicy = new PatchPromotionPolicyImplV1();
      return cachedPatchPolicy;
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


  private static ConfirmPromotionPaymentPolicy confirmPaymentPolicy() {
    ConfirmPromotionPaymentPolicy local = cachedConfirmPaymentPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedConfirmPaymentPolicy != null) return cachedConfirmPaymentPolicy;
      cachedConfirmPaymentPolicy = new ConfirmPromotionPaymentPolicyImplV1();
      return cachedConfirmPaymentPolicy;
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
              registrationPolicy(),
              patchPolicy(),
              rejectPolicy(),
              applyPolicy(),
              confirmPaymentPolicy(),
              softDeleteOrRestorePolicy(),
              hardDeletePolicy(),
              registrationPeriodPolicy(),
              processPromotionSchedulePolicy());
      return cachedPolicies;
    }
  }

  public static PromotionCompensateApplicationServiceV1 compensateApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort){
    PromotionCompensateApplicationServiceV1 local = cachedCompensateApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedCompensateApplicationService != null)
        return cachedCompensateApplicationService;
      cachedCompensateApplicationService =
          new PromotionCompensateApplicationServiceImplV1(
              paymentProviderGatewayService,
              paymentCommandOutboundPort,
              commandService(),
              notificationCommandOutboundPort,
              userQueryOutboundPort
          );
      return cachedCompensateApplicationService;
    }
  }

  public static PromotionApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      OrderQueryOutboundPortV1 orderQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    PromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      cachedApplicationService =
          new PromotionApplicationServiceImplV1(
              getApplicationService(
                  userQueryOutboundPort,
                  productQueryOutboundPort,
                  memeEmojiQueryOutboundPort,
                  emojiQueryOutboundPort,
                  orderQueryOutboundPort),
              deleteApplicationService(userQueryOutboundPort),
              registerApplicationService(
                  userQueryOutboundPort, productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              confirmPaymentApplicationService(
                  userQueryOutboundPort,
                  productQueryOutboundPort,
                  memeEmojiQueryOutboundPort,
                  emojiQueryOutboundPort,
                  paymentCommandOutboundPort,
                  paymentProviderGatewayService,
                  notificationCommandOutboundPort),
              patchApplicationService(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              rejectApplicationService(userQueryOutboundPort),
              refundApplicationService(
                  userQueryOutboundPort,
                  paymentCommandOutboundPort,
                  paymentProviderGatewayService),
              applyApplicationService(userQueryOutboundPort));
      return cachedApplicationService;
    }
  }

  private static GetPromotionApplicationServiceV1 getApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      OrderQueryOutboundPortV1 orderQueryOutboundPort) {
    GetPromotionApplicationServiceV1 local = cachedGetApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedGetApplicationService != null) return cachedGetApplicationService;
      cachedGetApplicationService =
          new GetPromotionApplicationServiceImplV1(
              queryService(),
              dailyPerformanceQueryService(),
              policies(),
              userQueryOutboundPort,
              targetResolver(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              orderQueryOutboundPort,
              clock());
      return cachedGetApplicationService;
    }
  }

  private static DeletePromotionApplicationServiceV1 deleteApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    DeletePromotionApplicationServiceV1 local = cachedDeleteApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDeleteApplicationService != null) return cachedDeleteApplicationService;
      cachedDeleteApplicationService =
          new DeletePromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              userQueryOutboundPort);
      return cachedDeleteApplicationService;
    }
  }

  private static RegisterPromotionApplicationServiceV1 registerApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort) {
    RegisterPromotionApplicationServiceV1 local = cachedRegisterApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRegisterApplicationService != null) return cachedRegisterApplicationService;
      cachedRegisterApplicationService =
          new RegisterPromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              targetResolver(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              userQueryOutboundPort
          );
      return cachedRegisterApplicationService;
    }
  }

  private static ConfirmPromotionPaymentApplicationServiceV1 confirmPaymentApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    ConfirmPromotionPaymentApplicationServiceV1 local = cachedConfirmPaymentApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedConfirmPaymentApplicationService != null)
        return cachedConfirmPaymentApplicationService;
      cachedConfirmPaymentApplicationService =
          new ConfirmPromotionPaymentApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              compensateApplicationService(
                  userQueryOutboundPort,
                  paymentCommandOutboundPort,
                  paymentProviderGatewayService,
                  notificationCommandOutboundPort),
              userQueryOutboundPort,
              targetResolver(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              paymentProviderGatewayService,
              paymentCommandOutboundPort,
              notificationCommandOutboundPort,
              schedulerService());
      return cachedConfirmPaymentApplicationService;
    }
  }

  private static PatchPromotionApplicationServiceV1 patchApplicationService(
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort) {
    PatchPromotionApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedPatchApplicationService != null) return cachedPatchApplicationService;
      cachedPatchApplicationService =
          new PatchPromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              targetResolver(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort));
      return cachedPatchApplicationService;
    }
  }

  private static RejectPromotionApplicationServiceV1 rejectApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    RejectPromotionApplicationServiceV1 local = cachedRejectApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRejectApplicationService != null) return cachedRejectApplicationService;
      cachedRejectApplicationService =
          new RejectPromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              userQueryOutboundPort);
      return cachedRejectApplicationService;
    }
  }

  private static RefundPromotionApplicationServiceV1 refundApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService) {
    RefundPromotionApplicationServiceV1 local = cachedRefundApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRefundApplicationService != null) return cachedRefundApplicationService;
      cachedRefundApplicationService =
          new RefundPromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              userQueryOutboundPort,
              paymentCommandOutboundPort,
              paymentProviderGatewayService);
      return cachedRefundApplicationService;
    }
  }

  private static ApplyPromotionApplicationServiceV1 applyApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    ApplyPromotionApplicationServiceV1 local = cachedApplyApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedApplyApplicationService != null) return cachedApplyApplicationService;
      cachedApplyApplicationService =
          new ApplyPromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              userQueryOutboundPort);
      return cachedApplyApplicationService;
    }
  }

  public static PromotionRetentionApplicationServiceV1 applicationRetentionService() {
    return new PromotionRetentionApplicationServiceImplV1(
        clock(),
        queryService(),
        commandService(),
        policies());
  }

  public static ProcessPromotionScheduleApplicationServiceV1 processScheduleApplicationService(
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      OrderQueryOutboundPortV1 orderQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    ProcessPromotionScheduleApplicationServiceV1 local = cachedScheduleApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedScheduleApplicationService != null) return cachedScheduleApplicationService;
      cachedScheduleApplicationService =
          new ProcessPromotionScheduleApplicationServiceImplV1(
              clock(),
              policies(),
              queryService(),
              commandService(),
              targetResolver(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              orderQueryOutboundPort,
              notificationCommandOutboundPort);
      return cachedScheduleApplicationService;
    }
  }

  public static ProcessDailyPromotionPerformanceApplicationServiceV1
      processDailyPerformanceApplicationService(
          ProductQueryOutboundPortV1 productQueryOutboundPort,
          MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
          EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
          OrderQueryOutboundPortV1 orderQueryOutboundPort) {
    ProcessDailyPromotionPerformanceApplicationServiceV1 local =
        cachedDailyPerformanceApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedDailyPerformanceApplicationService != null) {
        return cachedDailyPerformanceApplicationService;
      }
      cachedDailyPerformanceApplicationService =
          new ProcessDailyPromotionPerformanceApplicationServiceImplV1(
              clock(),
              queryService(),
              dailyPerformanceQueryService(),
              dailyPerformanceCommandService(),
              targetResolver(
                  productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort),
              orderQueryOutboundPort);
      return cachedDailyPerformanceApplicationService;
    }
  }

  public static PromotionQueryOutboundPortV1 queryOutboundPort(){
    PromotionQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedQueryOutboundPort != null) {
        return cachedQueryOutboundPort;
      }
      cachedQueryOutboundPort = new PromotionQueryOutboundPortImplV1(queryRepository());
      return cachedQueryOutboundPort;
    }
  }

  private static PromotionTargetResolver targetResolver(
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort) {
    return new PromotionTargetResolver(
        productQueryOutboundPort, memeEmojiQueryOutboundPort, emojiQueryOutboundPort);
  }
}

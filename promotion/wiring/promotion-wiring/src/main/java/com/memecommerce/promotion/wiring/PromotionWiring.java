package com.memecommerce.promotion.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.promotion.app.PromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.PromotionCompensateApplicationServiceImplV1;
import com.memecommerce.promotion.app.policy.patch.PromotionPatchPolicy;
import com.memecommerce.promotion.app.policy.patch.PromotionPatchPolicyImplV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.policy.PromotionPoliciesImplV1;
import com.memecommerce.promotion.app.policy.apply.PromotionApplyPolicy;
import com.memecommerce.promotion.app.policy.apply.PromotionApplyPolicyImplV1;
import com.memecommerce.promotion.app.policy.confirm.PromotionConfirmPaymentPolicy;
import com.memecommerce.promotion.app.policy.confirm.PromotionConfirmPaymentPolicyImplV1;
import com.memecommerce.promotion.app.policy.reject.PromotionRejectPolicy;
import com.memecommerce.promotion.app.policy.reject.PromotionRejectPolicyImplV1;
import com.memecommerce.promotion.app.policy.register.PromotionRegistrationPolicy;
import com.memecommerce.promotion.app.policy.register.PromotionRegistrationPolicyImplV1;
import com.memecommerce.promotion.app.policy.softdelete.PromotionSoftDeleteOrRestorePolicy;
import com.memecommerce.promotion.app.policy.softdelete.PromotionSoftDeleteOrRestorePolicyImplV1;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.repository.PromotionAtomicRepositoryImplV1;
import com.memecommerce.promotion.infra.repository.PromotionQueryRepositoryImplV1;
import com.memecommerce.promotion.infra.service.PromotionCommandServiceImplV1;
import com.memecommerce.promotion.infra.service.PromotionQueryServiceImplV1;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionCompensateApplicationServiceV1;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import com.memecommerce.promotion.port.repository.PromotionQueryRepositoryV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.platform.adapters.core.time.PlatformClocks;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class PromotionWiring {
  private PromotionWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memecommerce-promotions");

  private static volatile PromotionFactory cachedFactory;
  private static volatile PromotionValidator cachedValidator;
  private static volatile PromotionAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile PromotionQueryRepositoryV1 cachedQueryRepository;
  private static volatile PromotionCommandServiceV1 cachedCommandService;
  private static volatile PromotionQueryServiceV1 cachedQueryService;
  private static volatile PromotionRegistrationPolicy cachedRegistrationPolicy;
  private static volatile PromotionPatchPolicy cachedPatchPolicy;
  private static volatile PromotionRejectPolicy cachedRejectPolicy;
  private static volatile PromotionApplyPolicy cachedApplyPolicy;
  private static volatile PromotionConfirmPaymentPolicy cachedConfirmPaymentPolicy;
  private static volatile PromotionSoftDeleteOrRestorePolicy cachedSoftDeleteOrRestorePolicy;
  private static volatile PromotionPolicies cachedPolicies;
  private static volatile PromotionCompensateApplicationServiceV1 cachedCompensateApplicationService;
  private static volatile PromotionApplicationServiceV1 cachedApplicationService;

  private static DynamoDbClient ddb() { return AwsClients.DDB; }
  private static Clock clock() { return PlatformClocks.utc(); }

  public static PromotionValidator validator() {
    PromotionValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new PromotionValidator();
      return cachedValidator;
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

  public static PromotionCommandServiceV1 commandService() {
    PromotionCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService =
          new PromotionCommandServiceImplV1(clock(), factory(), atomicRepository());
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

  private static PromotionRegistrationPolicy registrationPolicy() {
    PromotionRegistrationPolicy local = cachedRegistrationPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRegistrationPolicy != null) return cachedRegistrationPolicy;
      cachedRegistrationPolicy = new PromotionRegistrationPolicyImplV1();
      return cachedRegistrationPolicy;
    }
  }

  private static PromotionPatchPolicy patchPolicy() {
    PromotionPatchPolicy local = cachedPatchPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedPatchPolicy != null) return cachedPatchPolicy;
      cachedPatchPolicy = new PromotionPatchPolicyImplV1();
      return cachedPatchPolicy;
    }
  }

  private static PromotionRejectPolicy rejectPolicy() {
    PromotionRejectPolicy local = cachedRejectPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedRejectPolicy != null) return cachedRejectPolicy;
      cachedRejectPolicy = new PromotionRejectPolicyImplV1();
      return cachedRejectPolicy;
    }
  }

  private static PromotionApplyPolicy applyPolicy() {
    PromotionApplyPolicy local = cachedApplyPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedApplyPolicy != null) return cachedApplyPolicy;
      cachedApplyPolicy = new PromotionApplyPolicyImplV1();
      return cachedApplyPolicy;
    }
  }

  private static PromotionSoftDeleteOrRestorePolicy softDeleteOrRestorePolicy() {
    PromotionSoftDeleteOrRestorePolicy local = cachedSoftDeleteOrRestorePolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedSoftDeleteOrRestorePolicy != null) return cachedSoftDeleteOrRestorePolicy;
      cachedSoftDeleteOrRestorePolicy = new PromotionSoftDeleteOrRestorePolicyImplV1();
      return cachedSoftDeleteOrRestorePolicy;
    }
  }

  private static PromotionConfirmPaymentPolicy confirmPaymentPolicy() {
    PromotionConfirmPaymentPolicy local = cachedConfirmPaymentPolicy;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedConfirmPaymentPolicy != null) return cachedConfirmPaymentPolicy;
      cachedConfirmPaymentPolicy = new PromotionConfirmPaymentPolicyImplV1();
      return cachedConfirmPaymentPolicy;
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
              softDeleteOrRestorePolicy());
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
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    PromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (PromotionWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      cachedApplicationService =
          new PromotionApplicationServiceImplV1(
              queryService(),
              commandService(),
              policies(),
              compensateApplicationService(
                  userQueryOutboundPort,
                  paymentCommandOutboundPort,
                  paymentProviderGatewayService,
                  notificationCommandOutboundPort),
              userQueryOutboundPort,
              productQueryOutboundPort,
              paymentQueryOutboundPort,
              paymentCommandOutboundPort,
              paymentProviderGatewayService,
              notificationCommandOutboundPort);
      return cachedApplicationService;
    }
  }
}

package com.memecommerce.product.wiring;

import com.memecommerce.commerce.catalog.wiring.outbox.export.CommerceCatalogOutboxExportWiring;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.ApproveRejectProductApplicationServiceImplV1;
import com.memecommerce.product.app.CheckProductApplicationServiceImplV1;
import com.memecommerce.product.app.DeleteProductApplicationServiceImplV1;
import com.memecommerce.product.app.ProductApplicationServiceImplV1;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.app.policy.ProductPoliciesImplV1;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicy;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicyImplV1;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductCommandServiceImplV1;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.wiring.query.infra.ProductQueryInfraWiring;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class ProductWiring {

  private ProductWiring() {
  }

  private static final String PRODUCT_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static final String PRODUCT_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
      .orElse("memeowhub-products-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static volatile ProductTxnRepositoryImplV1 cachedTxnRepository;
  private static volatile ProductValidator cachedValidator;
  private static volatile DeleteProductPolicy cachedDeleteProductPolicy;
  private static volatile ApproveRejectProductPolicyImplV1 cachedApproveProductPolicy;
  private static volatile ProductPolicies cachedProductPolicies;
  private static volatile ProductCommandServiceV1 cachedCommandService;
  private static volatile DeleteProductApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile ApproveRejectProductApplicationServiceV1 cachedApproveRejectApplicationService;
  private static volatile CheckProductApplicationServiceV1 cachedCheckApplicationService;
  private static volatile ProductApplicationServiceV1 cachedApplicationService;
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
  public static ProductValidator validator() {
    ProductValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new ProductValidator();
      return cachedValidator;
    }
  }

  private static ProductTxnRepositoryImplV1 productTxnRepository(DynamoDbClient dynamoDbClient) {
    ProductTxnRepositoryImplV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedTxnRepository != null) return cachedTxnRepository;
      cachedTxnRepository = new ProductTxnRepositoryImplV1(
          dynamoDbClient, PRODUCT_TABLE, PRODUCT_OUTBOX_TABLE, validator());
      return cachedTxnRepository;
    }
  }

  public static ProductCommandServiceV1 commandService(DynamoDbClient dynamoDbClient) {
    ProductCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService =
          new ProductCommandServiceImplV1(
              clock(),
              productTxnRepository(dynamoDbClient));
      return cachedCommandService;
    }
  }

  private static DeleteProductPolicy deleteProductPolicy() {
    DeleteProductPolicy local = cachedDeleteProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedDeleteProductPolicy != null) return cachedDeleteProductPolicy;
      cachedDeleteProductPolicy = new DeleteProductPolicyImplV1();
      return cachedDeleteProductPolicy;
    }
  }

  private static ApproveRejectProductPolicyImplV1 approveProductPolicy() {
    ApproveRejectProductPolicyImplV1 local = cachedApproveProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApproveProductPolicy != null) return cachedApproveProductPolicy;
      cachedApproveProductPolicy = new ApproveRejectProductPolicyImplV1();
      return cachedApproveProductPolicy;
    }
  }

  private static ProductPolicies productPolicies() {
    ProductPolicies local = cachedProductPolicies;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedProductPolicies != null) return cachedProductPolicies;
      cachedProductPolicies =
          new ProductPoliciesImplV1(
              deleteProductPolicy(),
              approveProductPolicy());
      return cachedProductPolicies;
    }
  }

  public static ProductApplicationServiceV1 productApplicationService(){
    ProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      UserQueryOutboundPortV1 userQueryOutboundPort = UserExportWiring.useOutboundPort(dynamoDbClient);
      cachedApplicationService =
          new ProductApplicationServiceImplV1(
              approveRejectProductApplicationService(userQueryOutboundPort),
              checkProductApplicationService(),
              deleteProductApplicationService(userQueryOutboundPort));
      return cachedApplicationService;
    }
  }

  public static DeleteProductApplicationServiceV1 deleteProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    DeleteProductApplicationServiceV1 local = cachedDeleteApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedDeleteApplicationService != null) return cachedDeleteApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedDeleteApplicationService =
          new DeleteProductApplicationServiceImplV1(
              ProductQueryInfraWiring.service(dynamoDbClient),
              commandService(dynamoDbClient),
              productPolicies(),
              userQueryOutboundPort,
              () -> CommerceCatalogOutboxExportWiring.outboundPort(dynamoDbClient),
              clock());
      return cachedDeleteApplicationService;
    }
  }

  public static DeleteProductApplicationServiceV1 deleteProductApplicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return deleteProductApplicationService(UserExportWiring.useOutboundPort(dynamoDbClient));
  }

  public static ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    ApproveRejectProductApplicationServiceV1 local = cachedApproveRejectApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApproveRejectApplicationService != null) return cachedApproveRejectApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedApproveRejectApplicationService =
          new ApproveRejectProductApplicationServiceImplV1(
              ProductQueryInfraWiring.service(dynamoDbClient),
              commandService(dynamoDbClient),
              productPolicies(),
              userQueryOutboundPort,
              NotificationExportWiring.outboundPort(dynamoDbClient));
      return cachedApproveRejectApplicationService;
    }
  }

  public static ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return approveRejectProductApplicationService(UserExportWiring.useOutboundPort(dynamoDbClient));
  }

  public static CheckProductApplicationServiceV1 checkProductApplicationService() {
    CheckProductApplicationServiceV1 local = cachedCheckApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCheckApplicationService != null) return cachedCheckApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedCheckApplicationService =
          new CheckProductApplicationServiceImplV1(
              ProductQueryInfraWiring.service(dynamoDbClient));
      return cachedCheckApplicationService;
    }
  }
}

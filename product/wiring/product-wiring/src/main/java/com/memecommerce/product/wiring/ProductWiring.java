package com.memecommerce.product.wiring;

import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.ApproveRejectProductApplicationServiceImplV1;
import com.memecommerce.product.app.DeleteProductApplicationServiceImplV1;
import com.memecommerce.product.app.ProductApplicationServiceImplV1;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.app.policy.ProductPoliciesImplV1;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicy;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicyImplV1;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductCommandServiceImplV1;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.wiring.query.infra.ProductQueryInfraWiring;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class ProductWiring {

  private ProductWiring() {}

  private static final String PRODUCT_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_TABLE")).orElse("memeowhub-products");
  private static final String PRODUCT_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
          .orElse("memeowhub-products-outbox");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
          .orElse("memeowhub-commerce-catalog-outbox-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static final LazyWiring<ProductTxnRepositoryImplV1> cachedTxnRepository =
      new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<ProductValidator> cachedValidator =
      new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<DeleteProductPolicy> cachedDeleteProductPolicy =
      new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<ApproveRejectProductPolicyImplV1> cachedApproveProductPolicy =
      new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<ProductPolicies> cachedProductPolicies =
      new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<ProductCommandServiceV1> cachedCommandService =
      new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<DeleteProductApplicationServiceV1>
      cachedDeleteApplicationService = new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<ApproveRejectProductApplicationServiceV1>
      cachedApproveRejectApplicationService = new LazyWiring<>(ProductWiring.class);
  private static final LazyWiring<ProductApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(ProductWiring.class);

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  public static ProductValidator validator() {
    return cachedValidator.get(() -> new ProductValidator());
  }

  private static ProductTxnRepositoryImplV1 productTxnRepository(DynamoDbClient dynamoDbClient) {
    return cachedTxnRepository.get(
        () ->
            new ProductTxnRepositoryImplV1(
                dynamoDbClient,
                PRODUCT_TABLE,
                PRODUCT_OUTBOX_TABLE,
                COMMERCE_CATALOG_OUTBOX_TABLE,
                validator()));
  }

  public static ProductCommandServiceV1 commandService(DynamoDbClient dynamoDbClient) {
    return cachedCommandService.get(
        () -> new ProductCommandServiceImplV1(clock(), productTxnRepository(dynamoDbClient)));
  }

  private static DeleteProductPolicy deleteProductPolicy() {
    return cachedDeleteProductPolicy.get(() -> new DeleteProductPolicyImplV1());
  }

  private static ApproveRejectProductPolicyImplV1 approveProductPolicy() {
    return cachedApproveProductPolicy.get(() -> new ApproveRejectProductPolicyImplV1());
  }

  private static ProductPolicies productPolicies() {
    return cachedProductPolicies.get(
        () -> new ProductPoliciesImplV1(deleteProductPolicy(), approveProductPolicy()));
  }

  public static ProductApplicationServiceV1 productApplicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          UserQueryOutboundPortV1 userQueryOutboundPort =
              UserExportWiring.useOutboundPort(dynamoDbClient);
          return new ProductApplicationServiceImplV1(
              approveRejectProductApplicationService(userQueryOutboundPort),
              deleteProductApplicationService(userQueryOutboundPort));
        });
  }

  public static DeleteProductApplicationServiceV1 deleteProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    return cachedDeleteApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new DeleteProductApplicationServiceImplV1(
              ProductQueryInfraWiring.service(dynamoDbClient),
              commandService(dynamoDbClient),
              productPolicies(),
              userQueryOutboundPort,
              clock());
        });
  }

  public static DeleteProductApplicationServiceV1 deleteProductApplicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return deleteProductApplicationService(UserExportWiring.useOutboundPort(dynamoDbClient));
  }

  public static ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    return cachedApproveRejectApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ApproveRejectProductApplicationServiceImplV1(
              ProductQueryInfraWiring.service(dynamoDbClient),
              commandService(dynamoDbClient),
              productPolicies(),
              userQueryOutboundPort,
              NotificationExportWiring.outboundPort(dynamoDbClient),
              clock());
        });
  }

  public static ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return approveRejectProductApplicationService(UserExportWiring.useOutboundPort(dynamoDbClient));
  }
}

package com.memecommerce.product.wiring.crud;

import com.memecommerce.settlement.wiring.SettlementWiring;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.crud.CreateProductApplicationServiceImplV1;
import com.memecommerce.product.app.crud.PatchProductApplicationServiceImplV1;
import com.memecommerce.product.app.crud.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.crud.policy.CreateProductPolicyImplV1;
import com.memecommerce.product.app.crud.policy.ProductContentPolicy;
import com.memecommerce.product.app.crud.policy.ProductContentPolicyImplV1;
import com.memecommerce.product.app.crud.policy.UpdateProductPolicyImplV1;
import com.memecommerce.product.contract.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.infra.crud.repository.ProductCrudRepositoryV1;
import com.memecommerce.product.infra.crud.service.ProductCrudServiceImplV1;
import com.memecommerce.product.infra.crud.validator.ProductCrudValidator;
import com.memecommerce.product.port.crud.service.ProductCrudServiceV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductCrudWiring {
  private ProductCrudWiring() {}

  private static final String PRODUCT_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_TABLE")).orElse("memeowhub-products");
  private static final String PRODUCT_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
          .orElse("memeowhub-products-outbox");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
          .orElse("memeowhub-commerce-catalog-outbox-dev");

  private static final String INVENTORY_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_TABLE")).orElse("memeowhub-inventory-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<ProfanityFilter> cachedProfanityFilter =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<ProductContentPolicy> cachedProductContentPolicy =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<UpdateProductPolicyImplV1> cachedUpdateProductPolicy =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<CreateProductPolicyImplV1> cachedCreateProductPolicy =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<ProductFileCleanupCoordinator> cachedFileCleanupCoordinator =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<CreateProductApplicationServiceV1>
      cachedCreateApplicationService = new LazyWiring<>(UserExportWiring.class);
  private static final LazyWiring<PatchProductApplicationServiceV1>
      cachedPatchProductApplicationService = new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<ProductCrudServiceV1> cachedService =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<ProductCrudRepositoryV1> cachedRepository =
      new LazyWiring<>(ProductCrudWiring.class);
  private static final LazyWiring<ProductCrudValidator> cachedValidator =
      new LazyWiring<>(ProductCrudWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ProfanityFilter profanityFilter() {
    return cachedProfanityFilter.get(() -> ProfanityFilter.defaultFilter());
  }

  private static ProductContentPolicy productContentPolicy() {
    return cachedProductContentPolicy.get(() -> new ProductContentPolicyImplV1(profanityFilter()));
  }

  private static CreateProductPolicyImplV1 createProductPolicy() {
    return cachedCreateProductPolicy.get(
        () -> new CreateProductPolicyImplV1(productContentPolicy()));
  }

  private static UpdateProductPolicyImplV1 updateProductPolicy() {
    return cachedUpdateProductPolicy.get(
        () -> new UpdateProductPolicyImplV1(productContentPolicy()));
  }

  private static ProductFileCleanupCoordinator fileCleanupCoordinator(
      DynamoDbClient dynamoDbClient) {
    return cachedFileCleanupCoordinator.get(
        () -> new ProductFileCleanupCoordinator(FileExportWiring.outboundPort(dynamoDbClient)));
  }

  public static CreateProductApplicationServiceV1 createApplication() {
    return cachedCreateApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CreateProductApplicationServiceImplV1(
              clock(),
              service(dynamoDbClient),
              createProductPolicy(),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              fileCleanupCoordinator(dynamoDbClient),
              SettlementWiring.consentOutboundPort());
        });
  }

  public static PatchProductApplicationServiceV1 patchApplication() {
    return cachedPatchProductApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new PatchProductApplicationServiceImplV1(
              service(dynamoDbClient),
              updateProductPolicy(),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              InventoryExportWiring.outboundPort(dynamoDbClient),
              fileCleanupCoordinator(dynamoDbClient));
        });
  }

  private static ProductCrudServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new ProductCrudServiceImplV1(clock(), repository(dynamoDbClient)));
  }

  private static ProductCrudRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () ->
            new ProductCrudRepositoryV1(
                PRODUCT_TABLE,
                PRODUCT_OUTBOX_TABLE,
                INVENTORY_TABLE,
                COMMERCE_CATALOG_OUTBOX_TABLE,
                dynamoDbClient,
                validator()));
  }

  private static ProductCrudValidator validator() {
    return cachedValidator.get(() -> new ProductCrudValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}

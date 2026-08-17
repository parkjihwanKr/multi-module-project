package com.memecommerce.product.wiring.crud;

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
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductCrudWiring {
  private ProductCrudWiring(){}
  private static final String PRODUCT_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static final String PRODUCT_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_OUTBOX_TABLE"))
      .orElse("memeowhub-products-outbox");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE"))
      .orElse("memeowhub-commerce-catalog-outbox-dev");

  private static final String INVENTORY_TABLE
      = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventories-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile ProfanityFilter cachedProfanityFilter;
  private static volatile ProductContentPolicy cachedProductContentPolicy;
  private static volatile UpdateProductPolicyImplV1 cachedUpdateProductPolicy;
  private static volatile CreateProductPolicyImplV1 cachedCreateProductPolicy;
  private static volatile ProductFileCleanupCoordinator cachedFileCleanupCoordinator;
  private static volatile CreateProductApplicationServiceV1 cachedCreateApplicationService;
  private static volatile PatchProductApplicationServiceV1 cachedPatchProductApplicationService;
  private static volatile ProductCrudServiceV1 cachedService;
  private static volatile ProductCrudRepositoryV1 cachedRepository;
  private static volatile ProductCrudValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ProfanityFilter profanityFilter() {
    ProfanityFilter local = cachedProfanityFilter;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedProfanityFilter == null) {
        cachedProfanityFilter = ProfanityFilter.defaultFilter();
      }
      return cachedProfanityFilter;
    }
  }

  private static ProductContentPolicy productContentPolicy(){
    ProductContentPolicy local = cachedProductContentPolicy;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedProductContentPolicy != null) return cachedProductContentPolicy;
      cachedProductContentPolicy = new ProductContentPolicyImplV1(profanityFilter());
      return cachedProductContentPolicy;
    }
  }

  private static CreateProductPolicyImplV1 createProductPolicy() {
    CreateProductPolicyImplV1 local = cachedCreateProductPolicy;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedCreateProductPolicy != null) return cachedCreateProductPolicy;
      cachedCreateProductPolicy = new CreateProductPolicyImplV1(productContentPolicy());
      return cachedCreateProductPolicy;
    }
  }

  private static UpdateProductPolicyImplV1 updateProductPolicy() {
    UpdateProductPolicyImplV1 local = cachedUpdateProductPolicy;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedUpdateProductPolicy != null) return cachedUpdateProductPolicy;
      cachedUpdateProductPolicy = new UpdateProductPolicyImplV1(productContentPolicy());
      return cachedUpdateProductPolicy;
    }
  }

  private static ProductFileCleanupCoordinator fileCleanupCoordinator(DynamoDbClient dynamoDbClient){
    ProductFileCleanupCoordinator local = cachedFileCleanupCoordinator;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedFileCleanupCoordinator == null) {
        cachedFileCleanupCoordinator = new ProductFileCleanupCoordinator(
            FileExportWiring.outboundPort(dynamoDbClient)
        );
      }
      return cachedFileCleanupCoordinator;
    }
  }

  public static CreateProductApplicationServiceV1 createApplication(){
    CreateProductApplicationServiceV1 local = cachedCreateApplicationService;
    if (local != null) return local;

    synchronized (UserExportWiring.class) {
      if (cachedCreateApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedCreateApplicationService = new CreateProductApplicationServiceImplV1(
            clock(),
            service(dynamoDbClient),
            createProductPolicy(),
            UserExportWiring.useOutboundPort(dynamoDbClient),
            fileCleanupCoordinator(dynamoDbClient)
        );
      }
      return cachedCreateApplicationService;
    }
  }

  public static PatchProductApplicationServiceV1 patchApplication(){
    PatchProductApplicationServiceV1 local = cachedPatchProductApplicationService;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedPatchProductApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedPatchProductApplicationService = new PatchProductApplicationServiceImplV1(
            service(dynamoDbClient),
            updateProductPolicy(),
            UserExportWiring.useOutboundPort(dynamoDbClient),
            InventoryExportWiring.outboundPort(dynamoDbClient),
            fileCleanupCoordinator(dynamoDbClient)
        );
      }
      return cachedPatchProductApplicationService;
    }
  }

  private static ProductCrudServiceV1 service(DynamoDbClient dynamoDbClient) {
    ProductCrudServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedService != null) return cachedService;
      cachedService = new ProductCrudServiceImplV1(clock(), repository(dynamoDbClient));
      return cachedService;
    }
  }

  private static ProductCrudRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    ProductCrudRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new ProductCrudRepositoryV1(
          PRODUCT_TABLE, PRODUCT_OUTBOX_TABLE, INVENTORY_TABLE, COMMERCE_CATALOG_OUTBOX_TABLE,
          dynamoDbClient, validator());
      return cachedRepository;
    }
  }

  private static ProductCrudValidator validator() {
    ProductCrudValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ProductCrudWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new ProductCrudValidator();
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}

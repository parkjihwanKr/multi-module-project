package com.memecommerce.product.wiring;

import com.memecomerce.file.wiring.FileWiring;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.product.app.service.ProductApplicationServiceImplV1;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.infra.export.ProductOutboundPortImplV1;
import com.memecommerce.product.infra.repository.ProductCatalogTxnRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductServiceImplV1;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.txn.ProductCatalogTxnRepositoryV1;
import com.memecommerce.user.wiring.UserWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class ProductWiring {
  private ProductWiring() {}

  private static final String PRODUCT_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memecommerce-products");

  private static final String INVENTORY_TABLE = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memecommerce-inventory");

  private static DynamoDbClient ddb() { return AwsClients.DDB; }
  private static DynamoDbEnhancedClient enhancedDdb(){
    return AwsClients.ENH;
  }
  private static Clock clock() { return Clock.systemUTC(); }

  private static volatile ProductRepositoryV1 cachedRepository;
  private static volatile ProductCatalogTxnRepositoryV1 cachedCatalogTxnRepository;

  private static volatile ProductServiceV1 cachedService;
  private static volatile ProductApplicationServiceV1 cachedApplicationService;
  private static volatile ProductOutboundPortV1 cachedOutboundPort;

  // 1) product 내부 repo
  private static ProductRepositoryV1 productRepository() {
    ProductRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new ProductRepositoryImplV1(enhancedDdb(), PRODUCT_TABLE, ddb());
      return cachedRepository;
    }
  }

  // 2) catalog txn repo (Product + Inventory + UniqueName 등)
  private static ProductCatalogTxnRepositoryV1 productCatalogTxnRepository() {
    ProductCatalogTxnRepositoryV1 local = cachedCatalogTxnRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCatalogTxnRepository != null) return cachedCatalogTxnRepository;
      cachedCatalogTxnRepository = new ProductCatalogTxnRepositoryImplV1(
          ddb(), clock(), PRODUCT_TABLE, INVENTORY_TABLE);
      return cachedCatalogTxnRepository;
    }
  }

  // 3) domain service
  public static ProductServiceV1 productService() {
    ProductServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedService != null) return cachedService;

      ProductFactory productFactory = new ProductFactory(clock());
      ProductRepositoryV1 repo = productRepository();

      cachedService = new ProductServiceImplV1(productFactory, repo);
      return cachedService;
    }
  }

  // 4) app service
  public static ProductApplicationServiceV1 productApplicationService() {
    ProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      ProductServiceV1 productService = productService();
      ProductCatalogTxnRepositoryV1 catalogRepo = productCatalogTxnRepository();

      var userOutboundPort = UserWiring.useOutboundPort();
      var fileOutboundPort = FileWiring.useOutboundPort();
      // ※ create가 “원자 트랜잭션(Product+Inventory)”로 바뀌면
      //    InventoryOutboundPort 의존은 app에서 제거 가능
      var inventoryOutboundPort = InventoryWiring.useOutboundPort();

      cachedApplicationService = new ProductApplicationServiceImplV1(
          productService, catalogRepo,
          userOutboundPort, fileOutboundPort, inventoryOutboundPort
      );
      return cachedApplicationService;
    }
  }

  // 5) outbound port
  public static ProductOutboundPortV1 useOutboundPort() {
    ProductOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedOutboundPort != null) return cachedOutboundPort;

      ProductRepositoryV1 repo = productRepository();
      cachedOutboundPort = new ProductOutboundPortImplV1(repo);
      return cachedOutboundPort;
    }
  }
}

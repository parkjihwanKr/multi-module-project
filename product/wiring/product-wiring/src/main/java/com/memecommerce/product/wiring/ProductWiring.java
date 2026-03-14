package com.memecommerce.product.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.product.app.service.ProductApplicationServiceImplV1;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.infra.export.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.ProductOutboundPortImplV1;
import com.memecommerce.product.infra.export.ProductQueryOutboundPortImplV1;
import com.memecommerce.product.infra.repository.ProductAtomicRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductCatalogTxnRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductCrudRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductQueryServiceImplV1;
import com.memecommerce.product.infra.service.ProductServiceImplV1;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductCrudRepositoryV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.txn.ProductCatalogTxnRepositoryV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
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
  private static volatile ProductCrudRepositoryV1 cachedCrudRepository;
  private static volatile ProductAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile ProductFactory cachedFactory;
  private static volatile ProductServiceV1 cachedService;
  private static volatile ProductQueryServiceV1 cachedQueryService;
  private static volatile ProductApplicationServiceV1 cachedApplicationService;
  private static volatile ProductQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ProductCommandOutboundPortV1 cachedCommandOutboundPort;

  // 1) product factory
  private static ProductFactory productFactory() {
    ProductFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedFactory != null) return cachedFactory;
      cachedFactory = new ProductFactory(clock());
      return cachedFactory;
    }
  }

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

      cachedService = new ProductServiceImplV1(productFactory(), productRepository());
      return cachedService;
    }
  }

  // 3) domain service
  public static ProductQueryServiceV1 productQueryService() {
    ProductQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;
      cachedQueryService = new ProductQueryServiceImplV1(
          productFactory(), productCrudRepository(), productAtomicRepository());
      return cachedQueryService;
    }
  }

  // 4) app service
  public static ProductApplicationServiceV1 productApplicationService(
      UserOutboundPortV1 userOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort) {
    ProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new ProductApplicationServiceImplV1(
          productService(), productQueryService(),
          userOutboundPort, fileOutboundPort, inventoryQueryOutboundPort);
      return cachedApplicationService;
    }
  }

  // 5) outbound port
  public static ProductQueryOutboundPortV1 useQueryOutboundPort() {
    ProductQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;

      cachedQueryOutboundPort = new ProductQueryOutboundPortImplV1(
          productCrudRepository(), productAtomicRepository());
      return cachedQueryOutboundPort;
    }
  }

  // TODO : 클래스만 남겨둔 상황이기에, 당장에 연결할 필요가 없음.
  public static ProductCommandOutboundPortV1 useCommandOutboundPort(){
    ProductCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandOutboundPort != null) return cachedCommandOutboundPort;

      cachedCommandOutboundPort = new ProductCommandOutboundPortImplV1(null);
      return cachedCommandOutboundPort;
    }
  }
  public static ProductCrudRepositoryV1 productCrudRepository(){
    ProductCrudRepositoryV1 local = cachedCrudRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCrudRepository != null) return cachedCrudRepository;

      cachedCrudRepository = new ProductCrudRepositoryImplV1(enhancedDdb(), PRODUCT_TABLE);
      return cachedCrudRepository;
    }
  }

  public static ProductAtomicRepositoryV1 productAtomicRepository() {
    ProductAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedAtomicRepository != null) return cachedAtomicRepository;

      cachedAtomicRepository = new ProductAtomicRepositoryImplV1(PRODUCT_TABLE, ddb());
      return cachedAtomicRepository;
    }
  }


}

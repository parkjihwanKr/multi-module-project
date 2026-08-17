package com.memecommerce.commerce.catalog.wiring.search;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.search.repository.OpenSearchCatalogSearchRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.search.service.OpenSearchCommerceCatalogSearchServiceImplV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.platform.aws.opensearch.client.OpenSearchClient;
import com.memecommerce.platform.aws.opensearch.client.OpenSearchClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Optional;

public final class CommerceCatalogSearchWiring {

  private static volatile CommerceCatalogSearchServiceV1 cachedService;
  private static volatile OpenSearchClient cachedOpenSearchClient;
  private static volatile ObjectMapper cachedObjectMapper;

  private CommerceCatalogSearchWiring() {
  }

  public static CommerceCatalogSearchServiceV1 service() {
    CommerceCatalogSearchServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (CommerceCatalogSearchWiring.class) {
      if (cachedService == null) {
        cachedService = new OpenSearchCommerceCatalogSearchServiceImplV1(
            new OpenSearchCatalogSearchRepositoryImplV1(
                openSearchClient(), searchIndexName(), objectMapper()));
      }
      return cachedService;
    }
  }

  private static OpenSearchClient openSearchClient() {
    OpenSearchClient local = cachedOpenSearchClient;
    if (local != null) return local;

    synchronized (CommerceCatalogSearchWiring.class) {
      if (cachedOpenSearchClient == null) {
        cachedOpenSearchClient = OpenSearchClients.createServerless(
            requireEnv("OPENSEARCH_ENDPOINT"),
            Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2"));
      }
      return cachedOpenSearchClient;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (CommerceCatalogSearchWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static String searchIndexName() {
    return requireEnv("COMMERCE_CATALOG_SEARCH_INDEX_NAME");
  }

  private static String requireEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("필수 환경 변수가 없습니다: " + name);
    }
    return value.trim();
  }
}

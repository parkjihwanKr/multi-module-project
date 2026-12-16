package com.memecommerce.commerce.catalog.wiring.search;

import com.memecommerce.commerce.catalog.app.search.SearchCommerceCatalogApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.search.SearchRecommendedCommerceCatalogPageApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.infra.export.repository.ChatbotCatalogQueryDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.export.service.ChatbotCatalogQueryOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.search.repository.CommerceCatalogNameQueryDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.search.service.BedrockCommerceCatalogVectorSearchServiceImplV1;
import com.memecommerce.commerce.catalog.infra.search.service.CommerceCatalogNameSearchServiceImplV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.platform.aws.bedrock.BedrockClients;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import java.time.Clock;
import software.amazon.awssdk.regions.Region;

public final class CommerceCatalogSearchWiring {

  private CommerceCatalogSearchWiring() {}

  public static CommerceCatalogSearchServiceV1 service() {
    return TitleHolder.INSTANCE;
  }

  public static CommerceCatalogSearchServiceV1 recommendedService() {
    return RecommendationHolder.INSTANCE;
  }

  // 제목 검색 서비스는 최초 사용 시 생성되어 이후 Lambda 호출에서 재사용된다.
  private static final class TitleHolder {
    private static final CommerceCatalogSearchServiceV1 INSTANCE = createTitleSearch();
  }

  private static final class RecommendationHolder {
    private static final CommerceCatalogSearchServiceV1 INSTANCE = createRecommendedSearch();
  }

  private static CommerceCatalogSearchServiceV1 createTitleSearch() {
    // 후보 조회는 DynamoDB 이름 인덱스와 Bedrock TITLE 문서를 사용한다.
    // 후보의 현재 공개 상태·가격 확인은 원본 카탈로그 조회 포트에 맡긴다.
    var nameAdapter =
        new CommerceCatalogNameQueryDdbAdapterV1(
            AwsDdbClients.ddbClient(), required("CATALOG_TABLE"));
    return new SearchCommerceCatalogApplicationServiceImplV1(
        vectorService(CatalogSearchDocumentType.TITLE, "CATALOG_SEARCH_MIN_SCORE"),
        new CommerceCatalogNameSearchServiceImplV1(nameAdapter),
        catalogPort(),
        number("CATALOG_TITLE_MIN_JACCARD", "0.25"), System::nanoTime,
        PromotionQueryExportWiring.placementPort(), Clock.systemUTC());
  }

  private static CommerceCatalogSearchServiceV1 createRecommendedSearch() {
    return new SearchRecommendedCommerceCatalogPageApplicationServiceImplV1(
        vectorService(CatalogSearchDocumentType.RECOMMENDATION, "CATALOG_RECOMMENDATION_MIN_SCORE"),
        catalogPort());
  }

  private static BedrockCommerceCatalogVectorSearchServiceImplV1 vectorService(
      CatalogSearchDocumentType type, String scoreEnvironment) {
    // TITLE과 RECOMMENDATION은 같은 KB를 사용하며 문서 유형과 점수 하한을 각 경로에서 지정한다.
    Region region = Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
    return new BedrockCommerceCatalogVectorSearchServiceImplV1(
        BedrockClients.knowledgeRuntime(region),
        required("COMMERCE_CATALOG_KNOWLEDGE_BASE_ID"),
        number(scoreEnvironment, "0"),
        type);
  }

  private static ChatbotCatalogQueryOutboundPortImplV1 catalogPort() {
    var adapter =
        new ChatbotCatalogQueryDdbAdapterV1(AwsDdbClients.ddbClient(), required("CATALOG_TABLE"));
    return new ChatbotCatalogQueryOutboundPortImplV1(adapter);
  }

  private static double number(String name, String defaultValue) {
    return Double.parseDouble(System.getenv().getOrDefault(name, defaultValue));
  }

  private static String required(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("필수 환경 변수가 없습니다: " + name);
    }
    return value;
  }
}

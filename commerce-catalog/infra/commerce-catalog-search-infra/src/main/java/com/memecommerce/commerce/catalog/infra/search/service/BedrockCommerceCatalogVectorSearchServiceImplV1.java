package com.memecommerce.commerce.catalog.infra.search.service;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogVectorSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockagentruntime.BedrockAgentRuntimeClient;
import software.amazon.awssdk.services.bedrockagentruntime.model.FilterAttribute;
import software.amazon.awssdk.services.bedrockagentruntime.model.KnowledgeBaseQuery;
import software.amazon.awssdk.services.bedrockagentruntime.model.KnowledgeBaseRetrievalConfiguration;
import software.amazon.awssdk.services.bedrockagentruntime.model.KnowledgeBaseVectorSearchConfiguration;
import software.amazon.awssdk.services.bedrockagentruntime.model.RetrievalFilter;
import software.amazon.awssdk.services.bedrockagentruntime.model.RetrieveRequest;
import software.amazon.awssdk.services.bedrockagentruntime.model.RetrieveResponse;
import software.amazon.awssdk.services.bedrockagentruntime.model.SearchType;
import software.amazon.awssdk.services.bedrockagentruntime.model.ValidationException;

/** TITLE/RECOMMENDATION 문서를 분리해 조회한다. 코사인 계산은 S3 Vectors 인덱스가 수행한다. */
public final class BedrockCommerceCatalogVectorSearchServiceImplV1
    implements CommerceCatalogVectorSearchServiceV1 {
  private final BedrockAgentRuntimeClient client;
  private final String knowledgeBaseId;
  private final double minimumScore;
  private final CatalogSearchDocumentType documentType;

  public BedrockCommerceCatalogVectorSearchServiceImplV1(
      BedrockAgentRuntimeClient client, String knowledgeBaseId, double minimumScore) {
    this(client, knowledgeBaseId, minimumScore, CatalogSearchDocumentType.TITLE);
  }

  public BedrockCommerceCatalogVectorSearchServiceImplV1(
      BedrockAgentRuntimeClient client,
      String knowledgeBaseId,
      double minimumScore,
      CatalogSearchDocumentType documentType) {
    this.documentType = Objects.requireNonNull(documentType);
    this.client = Objects.requireNonNull(client);
    if (knowledgeBaseId == null || knowledgeBaseId.isBlank())
      throw new IllegalArgumentException("상품 검색 Knowledge Base ID는 필수입니다.");
    if (!Double.isFinite(minimumScore) || minimumScore < 0 || minimumScore > 1)
      throw new IllegalArgumentException("검색 점수 하한은 0~1이어야 합니다.");
    this.knowledgeBaseId = knowledgeBaseId;
    this.minimumScore = minimumScore;
  }

  @Override
  public PageResult<String> search(SearchCatalogsRequest request) {
    // 1) 메타데이터에서 문서 유형을 제한하고, 지정된 유형·카테고리·판매 상태를 적용한다.
    // 판매 상태가 생략되면 판매 중 또는 판매 예정 문서만 후보로 조회한다.
    var filters = new ArrayList<RetrievalFilter>();
    filters.add(equalsFilter("documentType", documentType.name()));
    if (!request.getSourceType().isEmpty())
      filters.add(equalsFilter("sourceType", request.getSourceType()));
    if (!request.getCategory().isEmpty())
      filters.add(equalsFilter("category", request.getCategory()));
    if (!request.getStatus().isEmpty()) filters.add(equalsFilter("status", request.getStatus()));
    else
      filters.add(
          RetrievalFilter.builder()
              .orAll(equalsFilter("status", "ON_SALE"), equalsFilter("status", "COMING_SOON"))
              .build());

    // 2) 태그는 모두 일치해야 하며 색상·사이즈는 각각 하나 이상 일치해야 한다.
    // 가격은 인덱스 문서 대신 최신 카탈로그 정보로 검사한다.
    request.getTags().forEach(tag -> filters.add(contains("tags", tag.getCode())));
    if (!request.getColors().isEmpty()) filters.add(anyOf("colors", request.getColors()));
    if (!request.getSizes().isEmpty()) filters.add(anyOf("sizes", request.getSizes()));
    // 검색어 원문을 의미 검색에 전달하고, Bedrock의 페이지 크기와 필터를 지정한다.
    var search =
        KnowledgeBaseVectorSearchConfiguration.builder()
            .numberOfResults(request.getLimit())
            .overrideSearchType(SearchType.SEMANTIC)
            .filter(combine(filters, false));
    var retrieveRequest =
        RetrieveRequest.builder()
            .knowledgeBaseId(knowledgeBaseId)
            .retrievalQuery(KnowledgeBaseQuery.builder().text(request.getTitle()).build())
            .retrievalConfiguration(
                KnowledgeBaseRetrievalConfiguration.builder()
                    .vectorSearchConfiguration(search.build())
                    .build());
    // 이 계층의 nextToken은 Bedrock이 발급한 공급자 토큰이다.
    if (!request.getNextToken().isEmpty()) retrieveRequest.nextToken(request.getNextToken());

    try {
      // 3) 유효한 유사도 점수와 문자열 catalogId가 있는 후보만 추출한다.
      // 최종 표시 정보는 이 응답의 문서 본문 대신 원본 카탈로그에서 읽는다.
      RetrieveResponse response = client.retrieve(retrieveRequest.build());
      List<String> ids =
          response.retrievalResults().stream()
              .filter(
                  item -> item.score() != null
                      && Double.isFinite(item.score())
                      && item.score() >= minimumScore)
              .map(item -> item.metadata().get("catalogId"))
              .filter(Objects::nonNull)
              .filter(Document::isString)
              .map(Document::asString)
              .filter(id -> !id.isBlank() && id.length() <= 256)
              .distinct()
              .toList();
      // 현재 결과가 점수 필터로 비어 있어도 토큰이 남아 있으면 다음 조회를 계속할 수 있다.
      String next = response.nextToken();
      return PageResult.of(ids, next, next != null && !next.isBlank());
    } catch (ValidationException exception) {
      throw new IllegalArgumentException("검색 조건 또는 페이지 토큰이 유효하지 않습니다.", exception);
    } catch (RuntimeException exception) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.SEARCH_FAILED, "상품 검색을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.");
    }
  }

  private static RetrievalFilter equalsFilter(String key, String value) {
    return RetrievalFilter.builder()
        .equalsValue(
            FilterAttribute.builder()
                .key(key)
                .value(Document.fromString(value))
                .build())
        .build();
  }

  private static RetrievalFilter contains(String key, String value) {
    return RetrievalFilter.builder()
        .listContains(
            FilterAttribute.builder()
                .key(key)
                .value(Document.fromString(value))
                .build())
        .build();
  }

  private static RetrievalFilter anyOf(String key, List<String> values) {
    List<RetrievalFilter> filters = values.stream().map(value -> contains(key, value)).toList();
    return combine(filters, true);
  }

  private static RetrievalFilter combine(List<RetrievalFilter> filters, boolean any) {
    if (filters.size() == 1) return filters.get(0);
    // Bedrock 필터 그룹당 조건 수를 맞추기 위해 같은 AND 또는 OR 연산으로 중첩한다.
    if (filters.size() > 5) {
      var groups = new ArrayList<RetrievalFilter>();
      for (int start = 0; start < filters.size(); start += 5)
        groups.add(combine(filters.subList(start, Math.min(start + 5, filters.size())), any));
      return combine(groups, any);
    }
    return any
        ? RetrievalFilter.builder().orAll(filters).build()
        : RetrievalFilter.builder().andAll(filters).build();
  }
}

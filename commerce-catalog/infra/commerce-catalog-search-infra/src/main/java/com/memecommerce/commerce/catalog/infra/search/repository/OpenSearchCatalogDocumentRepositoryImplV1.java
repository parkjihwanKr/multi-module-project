package com.memecommerce.commerce.catalog.infra.search.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchDocument;
import com.memecommerce.commerce.catalog.port.search.service.CatalogSearchDocumentIndexOutboundPortV1;
import com.memecommerce.commerce.catalog.port.search.usecase.command.UpsertCatalogSearchDocumentCommand;
import com.memecommerce.platform.aws.opensearch.client.OpenSearchClient;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.time.Instant;

public final class OpenSearchCatalogDocumentRepositoryImplV1
    implements CatalogSearchDocumentIndexOutboundPortV1 {

  private static final long INITIAL_VIEW_COUNT = 0L;

  private final OpenSearchClient openSearchClient;
  private final String searchIndexName;
  private final ObjectMapper objectMapper;

  public OpenSearchCatalogDocumentRepositoryImplV1(
      OpenSearchClient openSearchClient,
      String searchIndexName,
      ObjectMapper objectMapper) {
    this.openSearchClient = openSearchClient;
    this.searchIndexName = searchIndexName;
    this.objectMapper = objectMapper;
  }

  @Override
  public void upsert(UpsertCatalogSearchDocumentCommand command) {
    if (command == null) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_OBJECTS);
    }

    // OpenSearch는 현재 배포에서 검증하지 않으므로 문서 PUT을 수행하지 않는다.
    // String documentId = command.getId();
    // openSearchClient.execute(OpenSearchRequest.put(
    //     "/" + searchIndexName + "/_doc/" + encodePathSegment(documentId),
    //     objectMapper.writeValueAsString(toDocument(command, documentId))));
  }

  private CatalogSearchDocument toDocument(
      UpsertCatalogSearchDocumentCommand command, String documentId) {
    return CatalogSearchDocument.builder()
        .id(documentId)
        .title(command.getTitle())
        .sourceType(command.getSourceType())
        .description(command.getDescription())
        .price(new BigDecimal(command.getPrice()))
        .category(command.getCategory())
        .color(command.getColor())
        .size(command.getSize())
        .tags(command.getTags())
        .status(command.getStatus())
        .searchable(command.isSearchable())
        .searchBoostScore(command.getSearchBoostScore())
        .viewCount(INITIAL_VIEW_COUNT)
        .coverImageKey(command.getCoverImageKey())
        .ownerNickname(command.getOwnerNickname())
        .createdAt(Instant.parse(command.getCreatedAt()))
        .updatedAt(Instant.parse(command.getUpdatedAt()))
        .build();
  }

  private static String encodePathSegment(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }
}

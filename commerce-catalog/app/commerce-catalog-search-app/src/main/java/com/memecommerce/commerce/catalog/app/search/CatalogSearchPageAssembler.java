package com.memecommerce.commerce.catalog.app.search;

import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchCursor;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogVectorSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.common.pagination.PageResult;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

final class CatalogSearchPageAssembler {
  private final ChatbotCatalogQueryOutboundPortV1 catalogPort;
  private final LongSupplier nanoTime;

  CatalogSearchPageAssembler(ChatbotCatalogQueryOutboundPortV1 catalogPort, LongSupplier nanoTime) {
    this.catalogPort = Objects.requireNonNull(catalogPort);
    this.nanoTime = Objects.requireNonNull(nanoTime);
  }

  List<ChatbotCatalogSnapshot> load(
      SearchCatalogsRequest command, List<String> catalogIds, long startedAt) {
    // 후보의 ID로 현재 상품을 다시 읽는다. 삭제되었거나 요청 필터에서 벗어난 상품은 제외한다.
    List<ChatbotCatalogSnapshot> items = new ArrayList<>();
    for (String catalogId : catalogIds.stream().distinct().toList()) {
      checkTimeBudget(startedAt);
      var current = catalogPort.getPublicCandidate(GetChatbotCatalogQuery.of(catalogId));
      if (current.isPresent() && matches(command, current.get())) items.add(current.get());
    }
    return items;
  }

  List<String> vectorCandidates(
      CommerceCatalogVectorSearchServiceV1 service, SearchCatalogsRequest command, long startedAt) {
    var ids = new LinkedHashSet<String>();
    var visited = new HashSet<String>();
    String token = "";
    // Bedrock은 벡터 유사도로 페이지를 나눈다. 최종 광고 점수 순위를 정하려면
    // 클라이언트 limit에 도달했더라도 공급자의 나머지 페이지까지 먼저 모아야 한다.
    do {
      checkTimeBudget(startedAt);
      if (!visited.add(token)) throw new IllegalStateException("상품 검색 페이지가 반복되었습니다.");
      // 여기서 limit과 토큰은 Bedrock 조회 한도와 공급자 커서로 교체한다.
      var page = service.search(
          command.toBuilder()
              .limit(50)
              .nextToken(token)
              .build());
      checkTimeBudget(startedAt);
      ids.addAll(page.getItems());
      if (!page.isHasMore()) break;
      token = page.getNextCursor();
      if (token == null || token.isBlank()) throw new IllegalStateException("상품 검색 페이지 토큰이 없습니다.");
    } while (true);
    return List.copyOf(ids);
  }

  PageResult<SearchCatalogsResponse> page(
      SearchCatalogsRequest command, CatalogSearchDocumentType type,
      CatalogSearchCursor cursor, List<ChatbotCatalogSnapshot> ranked) {
    return page(command, type, cursor, ranked, List.of());
  }

  PageResult<SearchCatalogsResponse> page(
      SearchCatalogsRequest command, CatalogSearchDocumentType type,
      CatalogSearchCursor cursor, List<ChatbotCatalogSnapshot> ranked, List<String> promotedIds) {
    // 클라이언트 커서의 오프셋은 이번 요청에서 다시 조회하고 정렬한 결과에 적용한다.
    // 후보나 점수가 바뀌면 이전 요청과 페이지 경계가 달라질 수 있다.
    int end = Math.min(Integer.parseInt(cursor.getToken()), ranked.size());
    var items = new ArrayList<SearchCatalogsResponse>(command.getLimit());
    // 노출 기간이 끝난 프로모션의 자리를 건너뛰고 다음 결과로 페이지를 채운다.
    while (end < ranked.size() && items.size() < command.getLimit()) {
      ChatbotCatalogSnapshot item = ranked.get(end++);
      if (item != null) items.add(toResponse(item));
    }
    while (end < ranked.size() && ranked.get(end) == null) end++;
    boolean hasMore = end < ranked.size();
    // 읽지 않은 결과가 남아 있을 때만 다음 시작 위치를 담은 API 커서를 생성한다.
    String next = hasMore ? CatalogSearchCursor.encode(
        command, type, CatalogSearchCursor.Phase.RANKED, String.valueOf(end), promotedIds) : null;
    return PageResult.of(items, next, hasMore);
  }

  void checkTimeBudget(long startedAt) {
    // 최초 시작 시각부터 누적 시간을 계산한다. 진행 중인 외부 호출을 중단시키는 검사는 아니다.
    if (nanoTime.getAsLong() - startedAt >= TimeUnit.SECONDS.toNanos(25))
      throw new IllegalStateException("상품 검색 시간이 초과되었습니다.");
  }

  static SearchCatalogsResponse toResponse(ChatbotCatalogSnapshot item) {
    // 상세 화면은 원본 상품 ID를 사용한다. 카탈로그 ID는 후보 조회·중복 제거에 사용한다.
    return SearchCatalogsResponse.builder()
        .id(item.getSourceId())
        .sourceType(item.getSourceType())
        .status(item.getStatus())
        .title(item.getTitle())
        .description(item.getDescription())
        .category(item.getCategory())
        .color(item.getColors())
        .size(item.getSizes())
        .tags(item.getTags())
        .searchBoostScore(item.getSearchBoostScore())
        .price(new BigDecimal(item.getPrice()))
        .coverImageKey(item.getThumbnailImageKey())
        .build();
  }

  private static boolean matches(SearchCatalogsRequest command, ChatbotCatalogSnapshot item) {
    if (!item.isSearchable() || !List.of("ON_SALE", "COMING_SOON").contains(item.getStatus())) {
      return false;
    }

    // 생략된 필터는 제한하지 않는다. 지정된 유형·카테고리·상태는 현재 값과 같아야 한다.
    boolean sourceMatches =
        command.getSourceType().isEmpty() || command.getSourceType().equals(item.getSourceType());
    boolean categoryMatches =
        command.getCategory().isEmpty() || command.getCategory().equals(item.getCategory());
    boolean statusMatches =
        command.getStatus().isEmpty() || command.getStatus().equals(item.getStatus());
    // 태그는 요청한 값이 모두 있어야 하고, 색상과 사이즈는 각 목록에서 하나 이상 일치해야 한다.
    boolean tagsMatch =
        item.getTags().containsAll(command.getTags().stream().map(tag -> tag.getCode()).toList());
    boolean colorsMatch =
        command.getColors().isEmpty()
            || !Collections.disjoint(command.getColors(), item.getColors());
    boolean sizesMatch =
        command.getSizes().isEmpty() || !Collections.disjoint(command.getSizes(), item.getSizes());
    // 가격은 벡터 원문의 값 대신 최신 DynamoDB 가격으로 검증한다. 범위의 양쪽 끝은 포함한다.
    BigDecimal price = new BigDecimal(item.getPrice());
    boolean priceMatches =
        (command.getMinPrice() == null || price.compareTo(command.getMinPrice()) >= 0)
            && (command.getMaxPrice() == null || price.compareTo(command.getMaxPrice()) <= 0);

    return sourceMatches
        && categoryMatches
        && statusMatches
        && tagsMatch
        && colorsMatch
        && sizesMatch
        && priceMatches;
  }
}

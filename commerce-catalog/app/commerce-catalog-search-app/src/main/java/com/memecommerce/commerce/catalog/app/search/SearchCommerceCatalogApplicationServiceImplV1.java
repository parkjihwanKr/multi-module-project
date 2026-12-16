package com.memecommerce.commerce.catalog.app.search;

import static com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.PLACEMENT_LIMIT;
import static com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.Placement.SEARCH_BOOST;

import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchCursor;
import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchKeywordPolicy;
import com.memecommerce.commerce.catalog.app.search.policy.CatalogTitleSimilarityPolicy;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogNameSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogVectorSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.query.GetCommerceCatalogNamePageQuery;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.common.domain.catalog.CatalogSearchText;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class SearchCommerceCatalogApplicationServiceImplV1
    implements CommerceCatalogSearchServiceV1 {

  private static final CatalogSearchDocumentType DOCUMENT_TYPE = CatalogSearchDocumentType.TITLE;

  private final CommerceCatalogVectorSearchServiceV1 vectorService;
  private final CommerceCatalogNameSearchServiceV1 nameService;
  private final CatalogSearchPageAssembler assembler;
  private final CatalogTitleSimilarityPolicy similarityPolicy;
  private final LongSupplier nanoTime;
  private final PromotionPlacementOutboundPortV1 promotionPlacementPort;
  private final Clock clock;

  public SearchCommerceCatalogApplicationServiceImplV1(
      CommerceCatalogVectorSearchServiceV1 vectorService,
      CommerceCatalogNameSearchServiceV1 nameService,
      ChatbotCatalogQueryOutboundPortV1 catalogPort,
      double minimumJaccard) {
    this(vectorService, nameService, catalogPort, minimumJaccard, System::nanoTime);
  }

  public SearchCommerceCatalogApplicationServiceImplV1(
      CommerceCatalogVectorSearchServiceV1 vectorService,
      CommerceCatalogNameSearchServiceV1 nameService,
      ChatbotCatalogQueryOutboundPortV1 catalogPort,
      double minimumJaccard,
      LongSupplier nanoTime) {
    this(vectorService, nameService, catalogPort, minimumJaccard, nanoTime,
        (placement, now) -> List.of(), Clock.systemUTC());
  }

  public SearchCommerceCatalogApplicationServiceImplV1(
      CommerceCatalogVectorSearchServiceV1 vectorService,
      CommerceCatalogNameSearchServiceV1 nameService,
      ChatbotCatalogQueryOutboundPortV1 catalogPort,
      double minimumJaccard,
      LongSupplier nanoTime,
      PromotionPlacementOutboundPortV1 promotionPlacementPort,
      Clock clock) {
    this.promotionPlacementPort = Objects.requireNonNull(promotionPlacementPort);
    this.clock = Objects.requireNonNull(clock);
    this.vectorService = Objects.requireNonNull(vectorService);
    this.nameService = Objects.requireNonNull(nameService);
    this.nanoTime = Objects.requireNonNull(nanoTime);
    this.assembler = new CatalogSearchPageAssembler(catalogPort, nanoTime);
    this.similarityPolicy = new CatalogTitleSimilarityPolicy(minimumJaccard);
  }

  @Override
  public PageResult<SearchCatalogsResponse> search(SearchCatalogsRequest request) {
    // 1) 클라이언트 커서에서 최종 정렬 결과의 시작 위치를 복원한다.
    // 검색 유형·검색어·필터 등이 달라진 커서는 외부 조회 전에 거부한다.
    CatalogSearchCursor cursor = CatalogSearchCursor.decode(request, DOCUMENT_TYPE);
    if (CatalogSearchKeywordPolicy.isGreeting(request.getTitle())) return PageResult.empty();
    long startedAt = nanoTime.getAsLong();
    List<String> selectedIds = cursor.getPromotedIds();
    Map<String, ChatbotCatalogSnapshot> promoted = Map.of();
    boolean firstPage = request.getNextToken().isEmpty();
    if (firstPage || !selectedIds.isEmpty()) {
      var activeIds = promotionPlacementPort.getActiveCatalogIds(SEARCH_BOOST, clock.instant());
      var candidates = firstPage ? activeIds : selectedIds.stream().filter(activeIds::contains).toList();
      // 광고도 상품명 전체 일치 또는 검색어 전체 포함을 충족해야 한다.
      var selected = assembler.load(request, candidates, startedAt).stream()
          .map(item -> new RankedCatalog(item, similarityPolicy.compare(request.getTitle(), item.getTitle())))
          .filter(item -> item.match.containsAllSearchTerms())
          .sorted(Comparator.comparingInt((RankedCatalog item) -> item.match.getPriority()).reversed()
              .thenComparing(Comparator.comparingDouble(
                  (RankedCatalog item) -> item.match.getSimilarity()).reversed()))
          .limit(PLACEMENT_LIMIT)
          .map(item -> item.catalog)
          .toList();
      promoted = selected.stream().collect(Collectors.toMap(
          ChatbotCatalogSnapshot::getCatalogId, Function.identity()));
      if (firstPage) selectedIds = selected.stream().map(ChatbotCatalogSnapshot::getCatalogId).toList();
    }
    List<ChatbotCatalogSnapshot> organic = getRankedCatalogs(request, startedAt);
    var ranked = new ArrayList<ChatbotCatalogSnapshot>();
    for (String id : selectedIds) {
      // 페이지를 넘기는 사이 만료된 광고의 자리는 건너뛰되 일반 결과의 위치는 유지한다.
      ranked.add(promoted.get(id));
    }
    for (var item : organic) {
      if (!selectedIds.contains(item.getCatalogId())) ranked.add(item);
    }
    return assembler.page(request, DOCUMENT_TYPE, cursor, ranked, selectedIds);
  }

  private List<ChatbotCatalogSnapshot> getRankedCatalogs(SearchCatalogsRequest request, long startedAt) {

    // 2) SearchNameIndex에서 정규화된 전체 이름이 일치하는 카탈로그 ID를 모은다.
    // LinkedHashSet은 같은 상품이 여러 조회 경로에서 나와도 ID 하나만 유지한다.
    var ids = new LinkedHashSet<String>();
    var visited = new HashSet<String>();
    // 빈 토큰으로 DynamoDB 첫 페이지를 조회한다. API 커서와는 별개의 토큰이다.
    String token = "";
    do {
      // 요청의 25초 처리 예산을 넘겼으면 DynamoDB의 다음 페이지를 조회하지 않는다.
      assembler.checkTimeBudget(startedAt);
      // 이미 읽은 토큰이 돌아오면 같은 페이지 조회가 반복되므로 즉시 중단한다.
      if (!visited.add(token))
        throw new IllegalStateException("상품명 검색 페이지가 반복되었습니다.");
      GetCommerceCatalogNamePageQuery query = GetCommerceCatalogNamePageQuery.of(
          CatalogSearchText.nameKey(request.getTitle()), token, 50);
      PageResult<String> exact = nameService.getExactNamePage(query);
      assembler.checkTimeBudget(startedAt);
      ids.addAll(exact.getItems());
      if (!exact.isHasMore()) break;
      // 다음 페이지가 있다고 응답한 경우에만 이어서 읽을 토큰을 요구한다.
      token = exact.getNextCursor();
      if (token == null || token.isBlank())
        throw new IllegalStateException("상품명 검색 페이지 토큰이 없습니다.");
    } while (true);
    // 3) 공개 상품의 부분 이름 후보와 Bedrock TITLE 벡터 후보를 같은 ID 집합에 합친다.
    // 벡터 후보가 0건이면 앞서 수집한 DynamoDB 후보를 계속 사용한다.
    addPublicTitleCandidates(request, startedAt, ids);
    ids.addAll(assembler.vectorCandidates(vectorService, request, startedAt));

    // 4) ID별로 원본 테이블의 최신 상품을 읽어 공개 상태·요청 필터를 검증한다.
    // 인덱스에서 가져온 이름 대신 최신 상품명으로 숫자와 문자 유사도를 다시 확인한다.
    List<RankedCatalog> ranked = new ArrayList<>();
    for (ChatbotCatalogSnapshot item : assembler.load(request, List.copyOf(ids), startedAt)) {
      var match = similarityPolicy.compare(request.getTitle(), item.getTitle());
      if (match.isAccepted()) {
        ranked.add(new RankedCatalog(item, match));
      }
    }
    // 5) 광고 점수 내림차순으로 정렬한다. 동점이면 이름 일치 등급, 자카드 점수 순이다.
    // 모든 점수가 같으면 카탈로그 ID 오름차순을 사용해 순서를 결정한다.
    ranked.sort(
        Comparator.comparingLong((RankedCatalog item) -> item.catalog.getSearchBoostScore())
            .reversed()
            .thenComparing(Comparator.comparingInt((RankedCatalog item) -> item.match.getPriority()).reversed())
            .thenComparing(
                Comparator.comparingDouble((RankedCatalog item) -> item.match.getSimilarity())
                    .reversed())
            .thenComparing(item -> item.catalog.getCatalogId()));
    return ranked.stream().map(item -> item.catalog).toList();
  }

  private void addPublicTitleCandidates(SearchCatalogsRequest request, long startedAt,
      LinkedHashSet<String> ids) {
    // 유형·판매 상태가 지정된 경우 해당 파티션만 조회한다.
    // 생략되면 지원하는 유형의 판매 중·판매 예정 파티션을 각각 조회한다.
    List<String> sourceTypes = request.getSourceType().isEmpty()
        ? List.of("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM") : List.of(request.getSourceType());
    List<String> statuses = request.getStatus().isEmpty()
        ? List.of("ON_SALE", "COMING_SOON") : List.of(request.getStatus());
    for (String sourceType : sourceTypes) {
      for (String status : statuses) {
        // 페이지 토큰은 파티션마다 독립적이므로 전환할 때 초기화한다.
        var seen = new HashSet<String>();
        String token = "";
        do {
          assembler.checkTimeBudget(startedAt);
          if (!seen.add(token)) throw new IllegalStateException("부분 상품명 검색 페이지가 반복되었습니다.");
          var page = nameService.getPublicTitlePage(sourceType + "#" + status, token, 200);
          // GSI에서 읽은 이름으로 먼저 비교해 적합한 ID만 원본 테이블 조회 대상으로 남긴다.
          for (var candidate : page.getItems()) {
            if (similarityPolicy.compare(request.getTitle(), candidate.title()).isAccepted()) {
              ids.add(candidate.catalogId());
            }
          }
          if (!page.isHasMore()) break;
          token = page.getNextCursor();
          if (token == null || token.isBlank()) {
            throw new IllegalStateException("부분 상품명 검색 페이지 토큰이 없습니다.");
          }
        } while (true);
      }
    }
  }

  private static final class RankedCatalog {
    private final ChatbotCatalogSnapshot catalog;
    private final CatalogTitleSimilarityPolicy.Match match;

    private RankedCatalog(
        ChatbotCatalogSnapshot catalog, CatalogTitleSimilarityPolicy.Match match) {
      this.catalog = catalog;
      this.match = match;
    }
  }
}

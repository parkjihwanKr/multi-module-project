package com.memecommerce.commerce.catalog.app;

import static com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.PLACEMENT_LIMIT;
import static com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.Placement.CATEGORY_FEATURED;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class GetFeaturedCommerceCatalogPage {
  private final CommerceCatalogQueryServiceV1 queryService;
  private final PromotionPlacementOutboundPortV1 promotionPlacementPort;
  private final Clock clock;

  public PageResult<CommerceCatalog> getPage(GetCommerceCatalogSummaryQuery query) {
    PageRequest pageRequest = query.getPageRequest();
    if (pageRequest == null || query.isMine()
        || query.getStatuses().stream().noneMatch(GetFeaturedCommerceCatalogPage::isPublicStatus)) {
      return queryService.getSummaryPage(query);
    }
    int size = pageRequest.clampSize(PageRequestDefaults.MIN_SIZE, PageRequestDefaults.MAX_SIZE);
    var cursor = FeaturedCatalogPageCursor.decode(pageRequest.getCursor());
    Map<String, CommerceCatalog> loaded = new HashMap<>();
    List<String> featuredIds = cursor.featuredIds();
    if (pageRequest.getCursor() == null) {
      featuredIds = promotionPlacementPort.getActiveCatalogIds(CATEGORY_FEATURED, clock.instant())
          .stream().distinct().filter(id -> load(id, query, loaded) != null)
          .limit(PLACEMENT_LIMIT).toList();
    }
    if (featuredIds.isEmpty()) return queryService.getSummaryPage(query);

    // 1) 같은 목록 페이지 흐름에서는 처음 선택한 추천 상품의 순서를 유지한다.
    var items = new ArrayList<CommerceCatalog>(size);
    int shown = cursor.shownCount();
    if (shown < featuredIds.size()) {
      List<String> activeIds = pageRequest.getCursor() == null ? featuredIds
          : promotionPlacementPort.getActiveCatalogIds(CATEGORY_FEATURED, clock.instant());
      while (shown < featuredIds.size() && items.size() < size) {
        String id = featuredIds.get(shown++);
        if (!activeIds.contains(id)) continue;
        CommerceCatalog item = load(id, query, loaded);
        if (item != null) items.add(item);
      }
    }
    // 2) 남은 자리는 기존 목록 커서에서 이어 읽고 추천으로 선택한 상품은 제외한다.
    String nextCatalogCursor = cursor.catalogCursor();
    boolean hasMore = true;
    while (items.size() < size && hasMore) {
      var organicPage = queryService.getSummaryPage(query.toBuilder()
          .pageRequest(PageRequest.of(size - items.size(), nextCatalogCursor)).build());
      for (var item : organicPage.getItems()) {
        if (!featuredIds.contains(item.getId())) items.add(item);
      }
      if (organicPage.isHasMore()
          && (organicPage.getNextCursor() == null || organicPage.getNextCursor().equals(nextCatalogCursor))) {
        throw new IllegalStateException("상품 목록 커서가 진행되지 않았습니다.");
      }
      nextCatalogCursor = organicPage.getNextCursor();
      hasMore = organicPage.isHasMore();
      // 일반 목록의 필터에서 빈 페이지가 나오는 경우 다음 요청으로 넘긴다.
      if (organicPage.getItems().isEmpty()) break;
    }
    String next = hasMore ? new FeaturedCatalogPageCursor(nextCatalogCursor, featuredIds, shown).encode() : null;
    return PageResult.of(items, next, hasMore);
  }

  private CommerceCatalog load(
      String id, GetCommerceCatalogSummaryQuery query, Map<String, CommerceCatalog> loaded) {
    if (loaded.containsKey(id)) return loaded.get(id);
    CommerceCatalog item;
    try {
      item = queryService.getById(id);
    } catch (CommerceCatalogCustomException exception) {
      if (!CommerceCatalogExceptionCode.NOT_FOUND.getCode().equals(exception.getErrorCode())) throw exception;
      return null;
    }
    if (!isPublicStatus(item.getStatus()) || !query.getStatuses().contains(item.getStatus())
        || (query.getType() != CommerceCatalogType.ALL && query.getType() != item.getCatalogType())
        || (query.getCategory() != CommerceCatalogCategory.ALL && query.getCategory() != item.getCategory())
        || !item.getTags().containsAll(query.getTags())) {
      return null;
    }
    loaded.put(id, item);
    return item;
  }

  private static boolean isPublicStatus(CommerceCatalogStatus status) {
    return status == CommerceCatalogStatus.ON_SALE || status == CommerceCatalogStatus.COMING_SOON;
  }
}

package com.memecommerce.commerce.catalog.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.Placement;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GetFeaturedCommerceCatalogPageTest {
  @Test
  void limitsFeaturedProductsToFiveAndPreservesOrganicPaging() {
    var featuredIds = List.of("hidden", "ad1", "ad2", "ad3", "ad4", "ad5", "ad6");
    var all = List.of(item("ad1", CommerceCatalogStatus.ON_SALE), item("organic1", CommerceCatalogStatus.ON_SALE),
        item("ad5", CommerceCatalogStatus.ON_SALE), item("organic2", CommerceCatalogStatus.ON_SALE));
    var data = new HashMap<String, CommerceCatalog>();
    for (String id : featuredIds) {
      var catalog = item(id, CommerceCatalogStatus.ON_SALE);
      data.put(catalog.getId(), catalog);
    }
    var hidden = item("hidden", CommerceCatalogStatus.POLICY_VIOLATION);
    data.put(hidden.getId(), hidden);
    var placement = new GetFeaturedCommerceCatalogPage(
        new TestCatalogQueryService(data, all),
        (type, now) -> {
          assertEquals(Placement.CATEGORY_FEATURED, type);
          return featuredIds.stream().map(id -> "PRODUCT#" + id).toList();
        }, Clock.systemUTC());

    var query = GetCommerceCatalogSummaryQuery.builder()
        .type(CommerceCatalogType.ALL).category(CommerceCatalogCategory.ALL)
        .status(CommerceCatalogStatus.ON_SALE).tags(List.of()).pageRequest(PageRequest.of(3, null)).build();
    var first = placement.getPage(query);
    assertEquals(List.of("ad1", "ad2", "ad3"), first.getItems().stream().map(CommerceCatalog::getSourceId).toList());
    assertTrue(first.isHasMore());

    var second = placement.getPage(query.toBuilder().pageRequest(PageRequest.of(3, first.getNextCursor())).build());
    assertEquals(List.of("ad4", "ad5", "organic1"), second.getItems().stream().map(CommerceCatalog::getSourceId).toList());
    var third = placement.getPage(query.toBuilder().pageRequest(PageRequest.of(3, second.getNextCursor())).build());
    assertEquals(List.of("organic2"), third.getItems().stream().map(CommerceCatalog::getSourceId).toList());
    assertFalse(third.isHasMore());
  }

  private static CommerceCatalog item(String id, CommerceCatalogStatus status) {
    return CommerceCatalog.builder().sourceType("PRODUCT").sourceId(id).status(status)
        .catalogType(CommerceCatalogType.PRODUCT).build();
  }

  private record TestCatalogQueryService(Map<String, CommerceCatalog> byId, List<CommerceCatalog> items)
      implements CommerceCatalogQueryServiceV1 {
    @Override
    public PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query) {
      String cursor = query.getPageRequest().getCursor();
      int offset = cursor == null ? 0 : Integer.parseInt(cursor);
      int end = Math.min(items.size(), offset + query.getPageRequest().getSize());
      return PageResult.of(items.subList(offset, end), end < items.size() ? String.valueOf(end) : null);
    }

    @Override
    public CommerceCatalog getById(String id) {
      return byId.get(id);
    }

    @Override
    public boolean checkDuplicateName(String name) {
      throw new UnsupportedOperationException();
    }
  }
}

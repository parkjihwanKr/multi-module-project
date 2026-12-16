package com.memecommerce.commerce.catalog.app.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogNameSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.Placement;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SearchBoostPlacementTest {
  @Test
  void boostsAtMostFiveRelevantCampaignsWithoutDuplicatingOrganicResults() {
    var names = mock(CommerceCatalogNameSearchServiceV1.class);
    var catalog = mock(ChatbotCatalogQueryOutboundPortV1.class);
    when(names.getExactNamePage(any())).thenReturn(PageResult.of(List.of("ad2", "organic", "similar"), null));
    when(names.getPublicTitlePage(anyString(), anyString(), anyInt())).thenReturn(PageResult.empty());
    var campaigns = new ArrayList<>(List.of("unrelated", "similar", "hidden", "ad2", "ad3", "ad4", "ad5", "ad6", "ad1"));
    var records = new HashMap<String, ChatbotCatalogSnapshot>();
    for (String id : campaigns) {
      String title = switch (id) {
        case "ad1" -> "고양이 후드";
        case "unrelated" -> "강아지 사료";
        case "similar" -> "고양이 후디";
        default -> "고양이 후드 세트";
      };
      records.put(id, SearchCommerceCatalogApplicationServiceImplV1Test.item(id, title, "ON_SALE",
          !"hidden".equals(id), "RED", "12000"));
    }
    records.put("organic", SearchCommerceCatalogApplicationServiceImplV1Test.item(
        "organic", "고양이 후드", "ON_SALE", true, "RED", "12000"));
    when(catalog.getPublicCandidate(any())).thenAnswer(call -> Optional.ofNullable(records.get(
        call.getArgument(0, GetChatbotCatalogQuery.class).getCatalogId())));
    var service = new SearchCommerceCatalogApplicationServiceImplV1(
        request -> PageResult.empty(), names, catalog, .25, System::nanoTime,
        (placement, now) -> {
          assertEquals(Placement.SEARCH_BOOST, placement);
          return campaigns;
        }, Clock.systemUTC());
    var request = SearchCatalogsRequest.builder().title("고양이 후드").limit(3).build();

    var first = service.search(request);
    assertEquals(List.of("source-ad1", "source-ad2", "source-ad3"),
        first.getItems().stream().map(item -> item.getId()).toList());
    var second = service.search(request.toBuilder().nextToken(first.getNextCursor()).build());
    assertEquals(List.of("source-ad4", "source-ad5", "source-organic"),
        second.getItems().stream().map(item -> item.getId()).toList());
    assertTrue(second.isHasMore());
    var third = service.search(request.toBuilder().nextToken(second.getNextCursor()).build());
    assertEquals(List.of("source-similar"), third.getItems().stream().map(item -> item.getId()).toList());
    assertFalse(third.isHasMore());

    campaigns.remove("ad4");
    var afterExpiration = service.search(request.toBuilder().nextToken(first.getNextCursor()).build());
    assertEquals(List.of("source-ad5", "source-organic", "source-similar"),
        afterExpiration.getItems().stream().map(item -> item.getId()).toList());
    assertFalse(afterExpiration.isHasMore());
    assertTrue(service.search(request.toBuilder().title("안녕!").build()).getItems().isEmpty());
  }
}

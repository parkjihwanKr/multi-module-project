package com.memecommerce.commerce.catalog.app.search;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchCursor;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogNameSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogVectorSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearchCommerceCatalogApplicationServiceImplV1Test {
  private final CommerceCatalogVectorSearchServiceV1 vectors = mock(CommerceCatalogVectorSearchServiceV1.class);
  private final CommerceCatalogNameSearchServiceV1 names = mock(CommerceCatalogNameSearchServiceV1.class);
  private final ChatbotCatalogQueryOutboundPortV1 catalog = mock(ChatbotCatalogQueryOutboundPortV1.class);
  private final SearchCommerceCatalogApplicationServiceImplV1 service =
      new SearchCommerceCatalogApplicationServiceImplV1(vectors, names, catalog, .25);

  @BeforeEach
  void defaults() {
    when(names.getExactNamePage(any())).thenReturn(PageResult.empty());
    when(names.getPublicTitlePage(anyString(), anyString(), anyInt())).thenReturn(PageResult.empty());
    when(vectors.search(any())).thenReturn(PageResult.empty());
  }

  @Test
  void greetingsDoNotReturnUnrelatedProducts() {
    assertTrue(service.search(command("안녕!")).getItems().isEmpty());
    verifyNoInteractions(catalog);
    verify(vectors, never()).search(any());
    verify(names, never()).getExactNamePage(any());
  }

  @Test
  void partialNameAndPaddedNumberAreFoundWithoutVectorCandidates() {
    var one = new CommerceCatalogNameSearchServiceV1.TitleCandidate("one", "이모지-KB-01");
    var two = new CommerceCatalogNameSearchServiceV1.TitleCandidate("two", "이모지-02");
    when(names.getPublicTitlePage("PRODUCT#ON_SALE", "", 200))
        .thenReturn(PageResult.of(List.of(one), "next", true));
    when(names.getPublicTitlePage("PRODUCT#ON_SALE", "next", 200))
        .thenReturn(PageResult.of(List.of(two), null, false));
    Map<String, ChatbotCatalogSnapshot> data = Map.of(
        "one", item("one", "이모지-KB-01", "ON_SALE", true, "RED", "12000"),
        "two", item("two", "이모지-02", "ON_SALE", true, "RED", "12000"));
    when(catalog.getPublicCandidate(any())).thenAnswer(call -> Optional.ofNullable(data.get(
        call.getArgument(0, GetChatbotCatalogQuery.class).getCatalogId())));

    assertEquals(2, service.search(command("이모지")).getItems().size());
    assertEquals(List.of("source-one"), service.search(command("KB-1")).getItems().stream()
        .map(i -> i.getId()).toList());
  }

  @Test
  void exactNameSurvivesVectorMissAndDeduplicatesVectorHit() {
    when(names.getExactNamePage(any())).thenReturn(PageResult.of(List.of("exact"), null, false));
    when(vectors.search(any())).thenReturn(PageResult.of(List.of("exact", "similar"), null, false));
    when(catalog.getPublicCandidate(any())).thenReturn(
        Optional.of(item("exact", "고양이 후드", "ON_SALE", true, "RED", "12000")),
        Optional.of(item("similar", "고양이 귀여운 후드", "ON_SALE", true, "RED", "12000")));
    var result = service.search(command("고양이후드"));
    assertEquals(List.of("source-exact", "source-similar"), result.getItems().stream().map(i -> i.getId()).toList());
    assertFalse(result.isHasMore());
    verify(catalog, times(2)).getPublicCandidate(any());
  }

  @Test
  void higherBoostOnLaterProviderPagePrecedesExactHitBeforeClientPagination() {
    when(names.getExactNamePage(any())).thenReturn(PageResult.of(List.of("exact"), null, false));
    when(vectors.search(any())).thenAnswer(call -> {
      var query = (SearchCatalogsRequest) call.getArgument(0);
      assertEquals(50, query.getLimit());
      return query.getNextToken().isEmpty()
          ? PageResult.of(List.of("medium", "unrelated"), "provider+/=", true)
          : PageResult.of(List.of("high", "exact"), null, false);
    });
    Map<String, ChatbotCatalogSnapshot> data = Map.of(
        "exact", boosted("exact", "고양이 후드", 0),
        "medium", boosted("medium", "고양이 빨간 후드", 10),
        "high", boosted("high", "고양이 귀여운 후드", 100),
        "unrelated", boosted("unrelated", "강아지 사료", 999));
    when(catalog.getPublicCandidate(any())).thenAnswer(call -> Optional.ofNullable(data.get(
        ((GetChatbotCatalogQuery) call.getArgument(0)).getCatalogId())));
    var query = command("고양이 후드").toBuilder().limit(1).build();
    var first = service.search(query);
    assertEquals("source-high", first.getItems().get(0).getId());
    assertEquals(100L, first.getItems().get(0).getSearchBoostScore());
    var second = service.search(query.toBuilder().nextToken(first.getNextCursor()).build());
    assertEquals("source-medium", second.getItems().get(0).getId());
    var third = service.search(query.toBuilder().nextToken(second.getNextCursor()).build());
    assertEquals("source-exact", third.getItems().get(0).getId());
    assertFalse(third.isHasMore());
  }

  @Test
  void rechecksCurrentVisibilityOptionsAndPriceEvenForBoostedCandidates() {
    var query = command("고양이 후드").toBuilder().colors(List.of("RED")).minPrice(new BigDecimal("1000")).build();
    when(vectors.search(any())).thenReturn(PageResult.of(List.of("a", "b", "c", "d", "e", "f"), null, false));
    when(catalog.getPublicCandidate(any())).thenReturn(
        Optional.of(item("a", "고양이 빨간 후드", "ON_SALE", true, "RED", "12000")),
        Optional.of(item("b", "고양이 빨간 후드", "SOLD_OUT", true, "RED", "12000")),
        Optional.of(item("c", "고양이 빨간 후드", "ON_SALE", false, "RED", "12000")),
        Optional.of(item("d", "고양이 빨간 후드", "ON_SALE", true, "BLUE", "12000")),
        Optional.of(item("e", "고양이 빨간 후드", "ON_SALE", true, "RED", "100")),
        Optional.of(item("f", "고양이 빨간 후드", "POLICY_VIOLATION", false, "RED", "12000")));
    var result = service.search(query);
    assertEquals(List.of("source-a"), result.getItems().stream().map(i -> i.getId()).toList());
  }

  @Test
  void differentProductNumbersAreRejectedAndExactVectorHitsAreKept() {
    when(vectors.search(any())).thenReturn(PageResult.of(List.of("two", "one"), null, false));
    when(catalog.getPublicCandidate(any())).thenReturn(
        Optional.of(item("two", "상품#2", "ON_SALE", true, "RED", "1000")),
        Optional.of(item("one", "상품#1", "ON_SALE", true, "RED", "1000")));
    assertEquals(List.of("source-two"), service.search(command("상품2")).getItems().stream().map(i -> i.getId()).toList());
  }

  @Test
  void rejectsChangedFiltersAndOldOrMalformedCursors() {
    var query = command("후드");
    String cursor = CatalogSearchCursor.encode(query, CatalogSearchDocumentType.TITLE, CatalogSearchCursor.Phase.RANKED, "1");
    assertThrows(IllegalArgumentException.class, () -> service.search(query.toBuilder().status("COMING_SOON").nextToken(cursor).build()));
    assertThrows(IllegalArgumentException.class, () -> service.search(query.toBuilder().nextToken("bad").build()));
    verifyNoInteractions(catalog);
  }

  @Test
  void repeatedProviderTokensAndTimeBudgetFailWithoutReturningMisorderedPartialResults() {
    when(vectors.search(any())).thenReturn(PageResult.of(List.of(), "repeat", true));
    assertThrows(IllegalStateException.class, () -> service.search(command("후드")));
    var calls = new AtomicInteger();
    var timed = new SearchCommerceCatalogApplicationServiceImplV1(vectors, names, catalog, .25,
        () -> calls.getAndIncrement() == 0 ? 0 : TimeUnit.SECONDS.toNanos(25));
    assertThrows(IllegalStateException.class, () -> timed.search(command("후드")));
    verifyNoInteractions(catalog);
  }

  private static SearchCatalogsRequest command(String title) { return SearchCatalogsRequest.builder().title(title).build(); }

  static ChatbotCatalogSnapshot item(String id, String title, String status, boolean searchable, String color, String price) {
    return new ChatbotCatalogSnapshot(id, "source-" + id, "PRODUCT", title, "설명", price,
        "public/current.png", "FASHION", status, searchable, List.of("CUTE"), List.of(color), List.of("S"));
  }

  static ChatbotCatalogSnapshot boosted(String id, String title, long score) {
    return new ChatbotCatalogSnapshot(id, "source-" + id, "PRODUCT", title, "설명", "10000",
        "public/current.png", "FASHION", "ON_SALE", true, List.of("CUTE"), List.of("RED"), List.of("S"), score);
  }
}

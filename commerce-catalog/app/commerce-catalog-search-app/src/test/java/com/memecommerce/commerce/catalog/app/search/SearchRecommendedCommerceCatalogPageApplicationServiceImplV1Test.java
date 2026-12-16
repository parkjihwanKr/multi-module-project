package com.memecommerce.commerce.catalog.app.search;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchCursor;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogVectorSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.common.pagination.PageResult;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SearchRecommendedCommerceCatalogPageApplicationServiceImplV1Test {
  private final CommerceCatalogVectorSearchServiceV1 vectors = mock(CommerceCatalogVectorSearchServiceV1.class);
  private final ChatbotCatalogQueryOutboundPortV1 catalog = mock(ChatbotCatalogQueryOutboundPortV1.class);
  private final SearchRecommendedCommerceCatalogPageApplicationServiceImplV1 service =
      new SearchRecommendedCommerceCatalogPageApplicationServiceImplV1(vectors, catalog);

  @Test
  void ordersAllProviderPagesByBoostAndKeepsSemanticOrderForTiesBeforePagination() {
    when(vectors.search(any())).thenAnswer(call -> {
      var query = (SearchCatalogsRequest) call.getArgument(0);
      return query.getNextToken().isEmpty()
          ? PageResult.of(List.of("cup", "a"), "opaque+/=", true)
          : PageResult.of(List.of("high", "b", "hidden"), null, false);
    });
    Map<String, ChatbotCatalogSnapshot> data = Map.of(
        "cup", SearchCommerceCatalogApplicationServiceImplV1Test.boosted("cup", "고양이 머그컵", 0),
        "a", SearchCommerceCatalogApplicationServiceImplV1Test.boosted("a", "집들이 쿠션", 10),
        "b", SearchCommerceCatalogApplicationServiceImplV1Test.boosted("b", "선물 키링", 10),
        "high", SearchCommerceCatalogApplicationServiceImplV1Test.boosted("high", "귀여운 스티커", 100),
        "hidden", SearchCommerceCatalogApplicationServiceImplV1Test.item("hidden", "집들이 선물", "POLICY_VIOLATION", false, "RED", "10000"));
    when(catalog.getPublicCandidate(any())).thenAnswer(call -> Optional.ofNullable(data.get(((GetChatbotCatalogQuery)call.getArgument(0)).getCatalogId())));
    var query = SearchCatalogsRequest.builder().title("친구 집들이 선물").limit(2).build();
    var first = service.search(query);
    assertEquals(List.of("source-high", "source-a"), first.getItems().stream().map(i -> i.getId()).toList());
    assertTrue(first.isHasMore());
    var second = service.search(query.toBuilder().nextToken(first.getNextCursor()).build());
    assertEquals(List.of("source-b", "source-cup"), second.getItems().stream().map(i -> i.getId()).toList());
    assertFalse(second.isHasMore());
    verify(vectors, times(2)).search(argThat(q -> q.getNextToken().equals("opaque+/=")));
  }

  @Test
  void cuteEmojiQueryFiltersCurrentCatalogAndKeepsOriginalQueryCursor() {
    when(vectors.search(any())).thenReturn(PageResult.of(List.of("emoji", "emoji2", "product"), null, false));
    var emoji = new ChatbotCatalogSnapshot("emoji", "emoji-source", "EMOJI", "이모지", "설명", "199",
        "public/emoji.png", "DIGITAL", List.of("CUTE"), List.of(), List.of());
    var emoji2 = new ChatbotCatalogSnapshot("emoji2", "emoji-source2", "EMOJI", "이모지2", "설명", "199",
        "public/emoji2.png", "DIGITAL", List.of("CUTE"), List.of(), List.of());
    when(catalog.getPublicCandidate(any())).thenAnswer(call -> switch (((GetChatbotCatalogQuery) call.getArgument(0)).getCatalogId()) {
      case "emoji" -> Optional.of(emoji);
      case "emoji2" -> Optional.of(emoji2);
      default -> Optional.of(SearchCommerceCatalogApplicationServiceImplV1Test.boosted("product", "귀여운 상품", 100));
    });
    var query = SearchCatalogsRequest.builder().title("큐트한 이모지 하나 추천해줘").limit(1).build();
    var first = service.search(query);
    assertEquals("emoji-source", first.getItems().get(0).getId());
    assertTrue(first.isHasMore());
    var second = service.search(query.toBuilder().nextToken(first.getNextCursor()).build());
    assertEquals("emoji-source2", second.getItems().get(0).getId());
    assertFalse(second.isHasMore());
    verify(vectors, times(2)).search(argThat(command -> command.getTitle().equals("귀여운 이모지 하나 추천해줘")
        && command.getSourceType().equals("EMOJI")
        && command.getTags().equals(List.of(com.memecommerce.common.domain.catalog.CatalogTag.CUTE))));
  }

  @Test
  void structuredMemeEmojiFiltersExcludeOtherTypesAndTags() {
    when(vectors.search(any())).thenReturn(PageResult.of(List.of("match", "emoji", "other-tag"), null, false));
    when(catalog.getPublicCandidate(any())).thenAnswer(call -> {
      String id = ((GetChatbotCatalogQuery) call.getArgument(0)).getCatalogId();
      return Optional.of(new ChatbotCatalogSnapshot(id, "source-" + id,
          id.equals("emoji") ? "EMOJI" : "MEME_EMOJI", "고양이", "로맨틱한 표정", "199", "public/image.png",
          "DIGITAL", List.of(id.equals("other-tag") ? "CUTE" : "ROMANTIC"), List.of(), List.of()));
    });
    var query = SearchCatalogsRequest.builder().title("상품명: 고양이\n설명: 로맨틱한 표정")
        .sourceType("MEME_EMOJI").category("DIGITAL")
        .tags(List.of(com.memecommerce.common.domain.catalog.CatalogTag.ROMANTIC)).build();
    var result = service.search(query);
    assertEquals(List.of("source-match"), result.getItems().stream().map(item -> item.getId()).toList());
    verify(vectors).search(argThat(command -> command.getSourceType().equals("MEME_EMOJI")
        && command.getCategory().equals("DIGITAL")
        && command.getTags().equals(query.getTags())
        && command.getTitle().contains("로맨틱한 표정")));
  }

  @Test
  void missingAndHiddenCandidatesDoNotCreateAnEmptyMorePage() {
    when(vectors.search(any())).thenReturn(PageResult.of(List.of("hidden"), null, false));
    when(catalog.getPublicCandidate(any())).thenReturn(Optional.empty());
    var result = service.search(SearchCatalogsRequest.builder().title("선물").build());
    assertTrue(result.getItems().isEmpty());
    assertFalse(result.isHasMore());
    assertNull(result.getNextCursor());
  }

  @Test
  void doesNotAcceptTitleCursorOrChangedQueryAndFilters() {
    var query = SearchCatalogsRequest.builder().title("선물").build();
    String titleCursor = CatalogSearchCursor.encode(query, CatalogSearchDocumentType.TITLE, CatalogSearchCursor.Phase.RANKED, "1");
    assertThrows(IllegalArgumentException.class, () -> service.search(query.toBuilder().nextToken(titleCursor).build()));
    String cursor = CatalogSearchCursor.encode(query, CatalogSearchDocumentType.RECOMMENDATION, CatalogSearchCursor.Phase.RANKED, "1");
    assertThrows(IllegalArgumentException.class, () -> service.search(query.toBuilder().title("후드").nextToken(cursor).build()));
    assertThrows(IllegalArgumentException.class, () -> service.search(query.toBuilder().status("COMING_SOON").nextToken(cursor).build()));
    verifyNoInteractions(vectors, catalog);
  }
}

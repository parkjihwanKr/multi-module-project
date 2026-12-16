package com.memecommerce.chatbot.app;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.chatbot.port.ChatbotIndexServiceV1;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import java.util.*;
import org.junit.jupiter.api.Test;

class ChatbotIndexApplicationServiceImplV1Test {
  @Test
  void deletesDocumentWhenProductIsHiddenOrRemoved() {
    var service = mock(ChatbotIndexServiceV1.class);
    var catalog = mock(ChatbotCatalogQueryOutboundPortV1.class);
    when(catalog.getPublicCandidate(any())).thenReturn(Optional.empty());
    new ChatbotIndexApplicationServiceImplV1(service, catalog).index("PRODUCT#gone");
    verify(service).delete("PRODUCT#gone");
    verify(service, never()).write(any(), any(), any());
  }

  @Test
  void indexesCategoryTagsColorAndSizeWithoutPrivateOwnerFields() {
    var service = mock(ChatbotIndexServiceV1.class);
    var catalog = mock(ChatbotCatalogQueryOutboundPortV1.class);
    when(catalog.getPublicCandidate(any()))
        .thenReturn(
            Optional.of(
                new ChatbotCatalogSnapshot(
                    "PRODUCT#p",
                    "p",
                    "PRODUCT",
                    "후드",
                    "따뜻한 후드",
                    "100",
                    "",
                    "FASHION",
                    List.of("CUTE"),
                    List.of("RED"),
                    List.of("S"))));
    new ChatbotIndexApplicationServiceImplV1(service, catalog).index("PRODUCT#p");
    verify(service)
        .index(
            argThat(
                candidate ->
                    candidate.getCategory().equals("FASHION")
                        && candidate.getTags().equals(List.of("CUTE"))
                        && candidate.getColors().equals(List.of("RED"))
                        && candidate.getSizes().equals(List.of("S"))
                        && candidate.getStatus().equals("ON_SALE")));
  }

  @Test
  void comingSoonCatalogIsIndexedWithItsCurrentStatus() {
    var service = mock(ChatbotIndexServiceV1.class);
    var catalog = mock(ChatbotCatalogQueryOutboundPortV1.class);
    when(catalog.getPublicCandidate(any()))
        .thenReturn(
            Optional.of(
                new ChatbotCatalogSnapshot(
                    "PRODUCT#p",
                    "p",
                    "PRODUCT",
                    "후드",
                    "",
                    "100",
                    "",
                    "FASHION",
                    "COMING_SOON",
                    true,
                    List.of(),
                    List.of(),
                    List.of())));
    new ChatbotIndexApplicationServiceImplV1(service, catalog).index("PRODUCT#p");
    verify(service).index(argThat(item -> item.getStatus().equals("COMING_SOON")));
    verify(service, never()).delete(any());
  }
}

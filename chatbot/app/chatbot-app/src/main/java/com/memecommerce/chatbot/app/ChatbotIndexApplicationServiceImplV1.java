package com.memecommerce.chatbot.app;

import com.memecommerce.chatbot.contract.ChatbotIndexApplicationServiceV1;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.chatbot.port.ChatbotIndexServiceV1;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import java.util.List;
import java.util.Optional;

public final class ChatbotIndexApplicationServiceImplV1
    implements ChatbotIndexApplicationServiceV1 {
  private final ChatbotIndexServiceV1 indexService;
  private final ChatbotCatalogQueryOutboundPortV1 catalogPort;

  public ChatbotIndexApplicationServiceImplV1(
      ChatbotIndexServiceV1 indexService, ChatbotCatalogQueryOutboundPortV1 catalogPort) {
    this.indexService = indexService;
    this.catalogPort = catalogPort;
  }

  @Override
  public void publish(List<String> catalogIds) {
    try {
      indexService.publish(catalogIds);
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  @Override
  public void index(String catalogId) {
    try {
      // 1) BC 간 포트로 현재 카탈로그의 공개 상태를 조회한다.
      Optional<ChatbotCatalogSnapshot> current =
          catalogPort
              .getPublicCandidate(GetChatbotCatalogQuery.of(catalogId))
              .filter(
                  item ->
                      item.isSearchable()
                          && List.of("ON_SALE", "COMING_SOON").contains(item.getStatus()));
      // 2) 비공개 문서는 제거하고 공개 문서 구성은 색인 서비스로 위임한다.
      if (current.isEmpty()) {
        indexService.delete(catalogId);
      } else {
        indexService.index(ChatbotCatalogConverter.from(current.get()));
      }
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  @Override
  public void syncKnowledgeBases() {
    try {
      indexService.syncKnowledgeBases();
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }
}

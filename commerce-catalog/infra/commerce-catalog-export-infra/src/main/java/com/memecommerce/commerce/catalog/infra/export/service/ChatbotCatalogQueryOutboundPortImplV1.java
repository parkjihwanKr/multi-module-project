package com.memecommerce.commerce.catalog.infra.export.service;

import java.util.Optional;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.infra.export.repository.ChatbotCatalogQueryDdbAdapterV1;
public final class ChatbotCatalogQueryOutboundPortImplV1 implements ChatbotCatalogQueryOutboundPortV1 {
  private final ChatbotCatalogQueryDdbAdapterV1 adapter;
  public ChatbotCatalogQueryOutboundPortImplV1(ChatbotCatalogQueryDdbAdapterV1 adapter) {
    this.adapter = adapter;
  }

  @Override
  public Optional<ChatbotCatalogSnapshot> getPublicCandidate(GetChatbotCatalogQuery query) {
    return adapter.getPublicCandidate(query);
  }
}


package com.memecommerce.commerce.catalog.port.export.service;

import java.util.Optional;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
public interface ChatbotCatalogQueryOutboundPortV1 {
  Optional<ChatbotCatalogSnapshot> getPublicCandidate(GetChatbotCatalogQuery query);
}


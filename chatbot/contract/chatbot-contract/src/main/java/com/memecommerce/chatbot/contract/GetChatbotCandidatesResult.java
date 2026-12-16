package com.memecommerce.chatbot.contract;

import com.memecommerce.chatbot.domain.ChatbotAssert;
import com.memecommerce.chatbot.domain.entity.ChatbotField;
import java.util.List;
import lombok.Getter;

@Getter
public final class GetChatbotCandidatesResult {
  private final List<String> catalogIds;

  public GetChatbotCandidatesResult(List<String> catalogIds) {
    this.catalogIds = ChatbotAssert.copyList(ChatbotField.CATALOG_IDS, catalogIds);
  }
}

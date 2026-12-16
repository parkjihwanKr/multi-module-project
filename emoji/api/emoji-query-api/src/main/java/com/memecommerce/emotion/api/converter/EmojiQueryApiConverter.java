package com.memecommerce.emotion.api.converter;

import com.memecommerce.emoji.port.usecase.request.GetEmojiPackRequest;

public final class EmojiQueryApiConverter {
  private EmojiQueryApiConverter() {}

  public static GetEmojiPackRequest toGetRequest(String id, String sub, String role) {
    return GetEmojiPackRequest.of(id, sub, role);
  }
}

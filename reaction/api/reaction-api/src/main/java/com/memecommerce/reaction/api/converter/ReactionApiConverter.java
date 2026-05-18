package com.memecommerce.reaction.api.converter;

import com.memecommerce.reaction.api.dto.ReactionRequestDto.CreateOneDto;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;

public class ReactionApiConverter {

  public static CancelReactionRequest toCancelRequest(String sub, String id) {
    return CancelReactionRequest.of(sub, id);
  }

  public static CreateReactionRequest toCreateRequest(String sub, CreateOneDto dto) {
    return CreateReactionRequest.of(
        sub,
        dto.getTargetType(),
        dto.getTargetId(),
        dto.getEmojiId(),
        dto.getMemeEmojiId());
  }
}

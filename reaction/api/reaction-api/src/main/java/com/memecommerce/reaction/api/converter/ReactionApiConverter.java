package com.memecommerce.reaction.api.converter;

import com.memecommerce.reaction.api.dto.ReactionRequestDto.CreateOneDto;
import com.memecommerce.reaction.port.usecase.request.CreateCommentReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreatePostReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;

public class ReactionApiConverter {

  public static CreateReactionRequest toCreateRequest(String sub, CreateOneDto dto) {
    return CreateReactionRequest.of(
        sub,
        dto.getTargetType(),
        dto.getTargetId(),
        dto.getEmojiId(),
        dto.getMemeEmojiId());
  }

  public static CreatePostReactionRequest toCreatePostRequest(
      String sub, CreateOneDto dto){
    return CreatePostReactionRequest.of(
        sub, dto.getTargetId(), dto.getEmojiId(), dto.getMemeEmojiId());
  }

  public static CreateCommentReactionRequest toCreateCommentRequest(
      String sub, CreateOneDto dto){
    return CreateCommentReactionRequest.of(
        sub, dto.getTargetId(), dto.getEmojiId(), dto.getMemeEmojiId());
  }
}

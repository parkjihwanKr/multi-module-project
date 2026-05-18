package com.memecommerce.reaction.port.usecase.response;

import com.memecommerce.reaction.domain.entity.Reaction;

public class CreateCommentReactionResponse {
  public static CreateCommentReactionResponse from(Reaction reaction){
    return new CreateCommentReactionResponse();
  }
}

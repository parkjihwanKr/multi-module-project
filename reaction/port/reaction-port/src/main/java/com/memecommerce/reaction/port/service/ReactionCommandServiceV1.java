package com.memecommerce.reaction.port.service;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;
import com.memecommerce.reaction.port.usecase.command.CreatePostReactionCommand;

public interface ReactionCommandServiceV1 {
  Reaction create(CreateReactionCommand command);
  Reaction create(CreatePostReactionCommand command);
}

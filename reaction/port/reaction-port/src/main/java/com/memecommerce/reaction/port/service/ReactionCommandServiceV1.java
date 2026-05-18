package com.memecommerce.reaction.port.service;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;

public interface ReactionCommandServiceV1 {
  Reaction create(CreateReactionCommand command);
  void deleteById(String id);
}

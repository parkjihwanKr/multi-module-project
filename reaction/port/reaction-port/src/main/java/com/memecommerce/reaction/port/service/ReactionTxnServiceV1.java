package com.memecommerce.reaction.port.service;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;
import com.memecommerce.reaction.port.usecase.command.PatchReactionCommand;

public interface ReactionTxnServiceV1 {
  Reaction createUnique(CreateReactionCommand command);
  void deleteUnique(Reaction reaction);
  Reaction patchUnique(Reaction before, PatchReactionCommand command);
}

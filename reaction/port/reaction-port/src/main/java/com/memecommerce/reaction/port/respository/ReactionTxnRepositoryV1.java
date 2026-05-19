package com.memecommerce.reaction.port.respository;

import com.memecommerce.reaction.domain.entity.Reaction;

public interface ReactionTxnRepositoryV1 {
  void saveWithUniqueGuard(Reaction reaction);
  void deleteWithUniqueGuard(Reaction reaction);
  void patchWithUniqueGuard(Reaction before, Reaction after);
}

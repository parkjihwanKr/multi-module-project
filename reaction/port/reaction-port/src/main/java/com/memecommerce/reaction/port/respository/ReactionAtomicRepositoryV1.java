package com.memecommerce.reaction.port.respository;

import com.memecommerce.reaction.domain.entity.Reaction;

public interface ReactionAtomicRepositoryV1 {
  void save(Reaction reaction);
  void deleteById(String id);
}

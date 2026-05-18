package com.memecommerce.reaction.port.app;

import com.memecommerce.reaction.domain.entity.Reaction;

public interface ReactionCompensateApplicationServiceV1{
  void compensateCreate(Reaction reaction, RuntimeException originalException);
  void compensateCancel(Reaction reaction, RuntimeException originalException);

}

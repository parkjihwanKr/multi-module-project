package com.memecommerce.reaction.infra.service;

import com.memecommerce.reaction.domain.factory.ReactionFactory;
import com.memecommerce.reaction.port.respository.ReactionAtomicRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionCommandServiceV1;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionCommandServiceImplV1 implements ReactionCommandServiceV1 {
  private final Clock clock;
  private final ReactionFactory factory;
  private final ReactionAtomicRepositoryV1 reactionAtomicRepository;
}

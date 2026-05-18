package com.memecommerce.reaction.infra.service;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.factory.ReactionFactory;
import com.memecommerce.reaction.port.respository.ReactionAtomicRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionCommandServiceV1;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionCommandServiceImplV1 implements ReactionCommandServiceV1 {
  private final Clock clock;
  private final ReactionFactory factory;
  private final ReactionAtomicRepositoryV1 reactionAtomicRepository;

  @Override
  public Reaction create(CreateReactionCommand command) {
    Reaction reaction = factory.of(
        command.getTargetId(), command.getTargetType(), command.getType(),
        command.getReactionEmojiId(), command.getSub(), getNow());
    reactionAtomicRepository.save(reaction);
    return reaction;
  }

  @Override
  public void deleteById(String id) {
    reactionAtomicRepository.deleteById(id);
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}

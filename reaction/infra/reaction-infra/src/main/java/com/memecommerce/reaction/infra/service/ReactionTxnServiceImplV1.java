package com.memecommerce.reaction.infra.service;

import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.factory.ReactionFactory;
import com.memecommerce.reaction.port.respository.ReactionTxnRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionTxnServiceV1;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;
import com.memecommerce.reaction.port.usecase.command.PatchReactionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionTxnServiceImplV1 implements ReactionTxnServiceV1 {
  private final Clock clock;
  private final ReactionFactory factory;
  private final ReactionTxnRepositoryV1 txnRepository;

  @Override
  public Reaction createUnique(CreateReactionCommand command) {
    Reaction reaction = factory.of(
        command.getTargetId(),
        command.getTargetType(),
        command.getType(),
        command.getReactionEmojiId(),
        command.getSub(),
        getNow());
    txnRepository.saveWithUniqueGuard(reaction);
    return reaction;
  }

  @Override
  public void deleteUnique(Reaction reaction) {
    txnRepository.deleteWithUniqueGuard(reaction);
  }

  @Override
  public Reaction patchUnique(Reaction before, PatchReactionCommand command) {
    Reaction after = factory.patchEmoji(
        before,
        command.getType(),
        command.getReactionEmojiId(),
        getNow());
    txnRepository.patchWithUniqueGuard(before, after);
    return after;
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}

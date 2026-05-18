package com.memecommerce.reaction.app;

import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
import com.memecommerce.comment.port.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.memeemoji.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.app.policy.ReactionPolicies;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.service.ReactionCommandServiceV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.usecase.command.CreateReactionCommand;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.response.CreateReactionResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionApplicationServiceImplV1 implements ReactionApplicationServiceV1 {

  private final ReactionPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final PostQueryOutboundPortV1 postQueryOutboundPort;
  private final PostCommandOutboundPortV1 postCommandOutboundPort;
  private final CommentQueryOutboundPortV1 commentQueryOutboundPort;
  private final CommentCommandOutboundPortV1 commentCommandOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final ReactionQueryServiceV1 queryService;
  private final ReactionCommandServiceV1 commandService;

  @Override
  public CreateReactionResponse create(CreateReactionRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    PostSnapshot postSnapshot = null;
    CommentSnapshot commentSnapshot = null;
    if (request.getTargetType() == ReactionTargetType.POST) {
      postSnapshot = postQueryOutboundPort.getSnapshotById(request.getTargetId());
    } else if (request.getTargetType() == ReactionTargetType.COMMENT) {
      commentSnapshot = commentQueryOutboundPort.getSnapshotById(request.getTargetId());
    } else {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }

    MemeEmojiSnapshot memeEmojiSnapshot = null;
    EmojiSnapshot emojiSnapshot = null;
    ReactionEmojiType type;
    String reactionEmojiId;
    if (request.getEmojiId() == null) {
      memeEmojiSnapshot = memeEmojiQueryOutboundPort.getSnapshotById(request.getMemeEmojiId());
      type = ReactionEmojiType.MEME;
      reactionEmojiId = memeEmojiSnapshot.getId();
    } else {
      emojiSnapshot = emojiQueryOutboundPort.getById(request.getEmojiId());
      type = ReactionEmojiType.DEFAULT;
      reactionEmojiId = emojiSnapshot.getId();
    }

    policies.validateCreate(
        userIdentitySnapshot,
        postSnapshot,
        commentSnapshot,
        memeEmojiSnapshot,
        emojiSnapshot,
        request);

    if (queryService.existsByTargetUserEmoji(
        request.getTargetType(),
        request.getTargetId(),
        userIdentitySnapshot.getSub(),
        type,
        reactionEmojiId)) {
      throw new ReactionCustomException(ReactionExceptionCode.ALREADY_EXISTS);
    }

    Reaction reaction = commandService.create(
        CreateReactionCommand.of(
            request.getTargetType(),
            request.getTargetId(),
            type,
            reactionEmojiId,
            userIdentitySnapshot.getSub()));

    increaseTargetReactionCount(reaction.getTargetTypeValue(), reaction.getTargetId());
    return CreateReactionResponse.from(reaction);
  }

  @Override
  public void cancel(CancelReactionRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Reaction reaction = queryService.getById(request.getId());

    policies.validateCancel(userIdentitySnapshot, reaction, request);

    commandService.deleteById(reaction.getId());
    decreaseTargetReactionCount(reaction.getTargetTypeValue(), reaction.getTargetId());
  }

  private void increaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.increaseReactionCount(targetId);
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }

  private void decreaseTargetReactionCount(ReactionTargetType targetType, String targetId) {
    if (targetType == ReactionTargetType.POST) {
      postCommandOutboundPort.decreaseReactionCount(targetId);
      return;
    }

    if (targetType == ReactionTargetType.COMMENT) {
      commentCommandOutboundPort.decreaseReactionCount(targetId);
      return;
    }

    throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
  }
}

package com.memecommerce.reaction.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.reaction.api.dto.ReactionRequestDto.CreateOneDto;
import com.memecommerce.reaction.api.dto.ReactionRequestDto.PatchOneDto;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.reaction.port.usecase.request.PatchReactionRequest;
import com.memecommerce.reaction.port.usecase.sort.ReactionPageSort;

public class ReactionApiConverter {

  public static CancelReactionRequest toCancelRequest(String sub, String id) {
    return CancelReactionRequest.of(sub, id);
  }

  public static CreateReactionRequest toCreateRequest(String sub, CreateOneDto dto) {
    ReactionTargetType parsedTargetType = ReactionTargetType.from(dto.getTargetType());
    ReactionEmojiType parsedEmojiType;
    parsedEmojiType = dto.getEmojiId() == null ? ReactionEmojiType.MEME_EMOJI : ReactionEmojiType.EMOJI;
    return CreateReactionRequest.builder()
        .sub(sub)
        .targetId(dto.getTargetId())
        .targetType(parsedTargetType)
        .emojiType(parsedEmojiType)
        .reactionEmojiId(dto.getEmojiId() == null ? dto.getMemeEmojiId() : dto.getEmojiId())
        .entitlementId(dto.getEntitlementId())
        .build();
  }

  public static GetReactionSummaryPageRequest toGetSummaryPageRequest(
      String targetType, String targetId, String emojiType,
      String sort, PageRequest pageRequest, String viewerSub){
    ReactionTargetType parsedTargetType = ReactionTargetType.from(targetType);
    ReactionEmojiType parsedEmojiType = ReactionEmojiType.from(emojiType);
    ReactionPageSort parsedSort = ReactionPageSort.from(sort);

    return GetReactionSummaryPageRequest.builder()
        .targetType(parsedTargetType)
        .targetId(targetId)
        .emojiType(parsedEmojiType)
        .sort(parsedSort)
        .pageRequest(pageRequest)
        .viewerSub(viewerSub)
        .build();
  }

  public static PatchReactionRequest toPatchRequest(
      String id, String sub, PatchOneDto dto){
    ReactionTargetType parsedTargetType = ReactionTargetType.from(dto.getTargetType());
    ReactionEmojiType parsedEmojiType;
    if (dto.getEmojiId() == null) {
      parsedEmojiType = ReactionEmojiType.MEME_EMOJI;
      return PatchReactionRequest.of(
          id, sub, dto.getTargetId(), parsedTargetType, parsedEmojiType, dto.getMemeEmojiId());
    } else {
      parsedEmojiType = ReactionEmojiType.EMOJI;
      return PatchReactionRequest.of(
          id, sub, dto.getTargetId(), parsedTargetType, parsedEmojiType, dto.getEmojiId());
    }
  }
}

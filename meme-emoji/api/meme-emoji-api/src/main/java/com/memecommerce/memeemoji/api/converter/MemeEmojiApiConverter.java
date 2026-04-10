package com.memecommerce.memeemoji.api.converter;

import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiRequest;

public class MemeEmojiApiConverter {
  public static CreateMemeEmojiRequest toCreateRequest(String sub, MemeEmojiRequestDto.CreateOneDto dto){
    return CreateMemeEmojiRequest.of(
        sub, dto.getMemeId(), dto.getEmojiId(),
        dto.getName(), dto.getDescription(), dto.getDetails());
  }

  public static ApproveMemeEmojiRequest toApproveRequest(String sub, String id){
    return ApproveMemeEmojiRequest.of(sub, id);
  }

  public static RejectMemeEmojiRequest toRejectRequest(String sub, String id, String reason){
    return RejectMemeEmojiRequest.of(sub, id, reason);
  }
}

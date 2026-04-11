package com.memecommerce.memeemoji.api.converter;

import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;

public class MemeEmojiApiConverter {
  public static CreateMemeEmojiDraftRequest toCreateDraftRequest(
      String sub, MemeEmojiRequestDto.CreateDraftOneDto dto){
    return CreateMemeEmojiDraftRequest.of(
        sub, dto.getMemeId(), dto.getEmojiId(),
        dto.getName(), dto.getDescription(), dto.getDetails());
  }

  public static ApproveMemeEmojiDraftRequest toApproveRequest(String sub, String id){
    return ApproveMemeEmojiDraftRequest.of(sub, id);
  }

  public static RejectMemeEmojiDraftRequest toRejectRequest(String sub, String id, String reason){
    return RejectMemeEmojiDraftRequest.of(sub, id, reason);
  }

  public static GetMemeEmojiRequest toGetRequest(String sub, String id){
    return GetMemeEmojiRequest.of(sub, id);
  }

  public static CreateMemeEmojiRequest toCreateRequest(){
    return CreateMemeEmojiRequest.of();
  }
}

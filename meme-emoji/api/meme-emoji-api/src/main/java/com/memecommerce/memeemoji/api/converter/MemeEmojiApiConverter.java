package com.memecommerce.memeemoji.api.converter;

import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;

public class MemeEmojiApiConverter {
  public static CreateMemeEmojiRequest toCreateRequest(String sub, MemeEmojiRequestDto.CreateOneDto dto){
    return CreateMemeEmojiRequest.of(
        sub, dto.getMemeId(), dto.getEmojiId(),
        dto.getName(), dto.getDescription(), dto.getDetails());
  }
}

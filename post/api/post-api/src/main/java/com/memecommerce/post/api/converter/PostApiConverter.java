package com.memecommerce.post.api.converter;

import com.memecommerce.post.api.dto.PostRequestDto.CreateOneDto;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;

public final class PostApiConverter {
  private PostApiConverter() {}

  public static CreatePostRequest toCreateRequest(
      String sub, CreateOneDto dto){
    return CreatePostRequest.of(
        sub,
        dto.getTitle(),
        dto.getContent(),
        dto.getType(),
        dto.getImageKeyList(),
        dto.getImages(),
        dto.isPinned());
  }
}

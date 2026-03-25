package com.memecommerce.emotion.api.converter;

import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiRequest;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.CreateOneDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ImageDto;
import java.util.List;

public class EmojiApiConverter {
  private EmojiApiConverter(){}

  public static CreateEmojiRequest toCreateRequest(String sub, CreateOneDto dto) {
    return CreateEmojiRequest.of(
        sub, dto.getName(), dto.getDescription(), toCreateImageRequests(dto.getImages()));
  }

  public static List<CreateEmojiImageRequest> toCreateImageRequests(List<ImageDto> imageDtoList){
    return imageDtoList.stream().map(EmojiApiConverter::toCreateImageRequest).toList();
  }

  private static CreateEmojiImageRequest toCreateImageRequest(ImageDto imageDto){
    return CreateEmojiImageRequest.of(
        imageDto.getSize(), imageDto.getMimeType(),
        imageDto.getFileKey(), imageDto.getOriginalFilename(), imageDto.getIsPrimary());
  }
}

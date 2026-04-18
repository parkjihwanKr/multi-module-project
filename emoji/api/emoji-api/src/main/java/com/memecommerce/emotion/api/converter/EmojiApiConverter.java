package com.memecommerce.emotion.api.converter;

import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiRequest;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.CreateOneDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ImageDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.PatchOneDto;
import java.util.List;

public class EmojiApiConverter {
  private EmojiApiConverter(){}

  public static CreateEmojiRequest toCreateRequest(String sub, CreateOneDto dto) {
    return CreateEmojiRequest.of(
        sub, dto.getName(), dto.getDescription(), dto.isDerivative(), toCreateImageRequests(dto.getImages()));
  }

  public static List<CreateEmojiImageRequest> toCreateImageRequests(List<ImageDto> imageDtoList){
    return imageDtoList.stream().map(EmojiApiConverter::toCreateImageRequest).toList();
  }

  public static List<PatchEmojiImageRequest> toPatchImageRequests(List<ImageDto> imageDtoList){
    return imageDtoList.stream().map(EmojiApiConverter::toPatchImageRequest).toList();
  }

  public static PatchEmojiRequest toPatchRequest(String sub, String emojiId, PatchOneDto dto){
    return PatchEmojiRequest.of(
        sub, emojiId, dto.getName(), dto.getDescription(), toPatchImageRequests(dto.getImages()));
  }

  public static ApproveEmojiRequest toApproveRequest(String emojiId, String sub){
    return ApproveEmojiRequest.of(emojiId, sub);
  }

  public static SoftDeleteEmojiRequest toSoftDeleteRequest(String id, String sub, boolean flags){
    return SoftDeleteEmojiRequest.of(id, sub, flags);
  }

  private static CreateEmojiImageRequest toCreateImageRequest(ImageDto imageDto){
    return CreateEmojiImageRequest.of(
        imageDto.getSize(), imageDto.getMimeType(),
        imageDto.getFileKey(), imageDto.getOriginalFilename(), imageDto.getIsPrimary());
  }

  private static PatchEmojiImageRequest toPatchImageRequest(ImageDto imageDto){
    return PatchEmojiImageRequest.of(
        imageDto.getSize(), imageDto.getMimeType(),
        imageDto.getFileKey(), imageDto.getOriginalFilename(), imageDto.getIsPrimary());
  }
}

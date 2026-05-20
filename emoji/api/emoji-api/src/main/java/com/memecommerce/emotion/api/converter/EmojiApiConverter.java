package com.memecommerce.emotion.api.converter;

import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiRequest;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.CreateOneDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ImageDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ApprovePackDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ApprovePackImageDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.PatchOneDto;
import java.util.List;

public class EmojiApiConverter {
  private EmojiApiConverter(){}

  public static CreateEmojiPackRequest toCreateRequest(String sub, CreateOneDto dto) {
    return CreateEmojiPackRequest.of(
        sub, dto.getName(), dto.getDescription(), dto.isDerivative(), toCreateImageRequests(dto.getImages()));
  }

  public static List<CreateEmojiImageRequest> toCreateImageRequests(List<ImageDto> imageDtoList){
    return imageDtoList.stream().map(EmojiApiConverter::toCreateImageRequest).toList();
  }

  public static List<PatchEmojiImageRequest> toPatchImageRequests(List<ImageDto> imageDtoList){
    if (imageDtoList == null) return List.of();
    return imageDtoList.stream().map(EmojiApiConverter::toPatchImageRequest).toList();
  }

  public static PatchEmojiRequest toPatchRequest(String sub, String emojiId, PatchOneDto dto){
    return PatchEmojiRequest.of(
        sub, emojiId, dto.getName(), dto.getDescription(), toPatchImageRequests(dto.getImages()));
  }

  public static ApproveEmojiPackRequest toApproveRequest(
      String emojiId, String sub, ApprovePackDto dto){
    return ApproveEmojiPackRequest.of(
        emojiId,
        sub,
        dto.getImages().stream()
            .map(EmojiApiConverter::toApproveImageRequest)
            .toList());
  }

  public static SoftDeleteEmojiPackRequest toSoftDeleteRequest(String id, String sub, boolean flags){
    return SoftDeleteEmojiPackRequest.of(id, sub, flags);
  }

  private static CreateEmojiImageRequest toCreateImageRequest(ImageDto imageDto){
    return CreateEmojiImageRequest.of(
        imageDto.getSize(), imageDto.getMimeType(),
        imageDto.getFileKey(), imageDto.getOriginalFilename(), imageDto.getIsPrimary());
  }

  public static PatchEmojiImageRequest toPatchImageRequest(
      ImageDto imageDto){
    return PatchEmojiImageRequest.of(
        imageDto.getId(),
        imageDto.getSize(), imageDto.getMimeType(),
        imageDto.getFileKey(), imageDto.getOriginalFilename(),
        imageDto.getIsPrimary());
  }

  public static PatchEmojiImageFileRequest toPatchImageFileRequest(
      String emojiId, String imageId, String sub, String role,
      ImageDto imageDto){
    return PatchEmojiImageFileRequest.of(
        emojiId, imageId, sub, role, imageDto.getSize(), imageDto.getMimeType(),
        imageDto.getFileKey(), imageDto.getOriginalFilename(), imageDto.getIsPrimary());
  }

  private static ApproveEmojiPackImageDecision toApproveImageRequest(
      ApprovePackImageDto dto) {
    return ApproveEmojiPackImageDecision.of(
        dto.getId(),
        dto.getApprove(),
        dto.getRejectReason());
  }
}

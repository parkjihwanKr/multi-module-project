package com.memecommerce.emotion.api.converter;

import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.CreateEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ApprovePackDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ApprovePackImageDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.CreateOneDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ImageDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.PatchOneDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.RefundOneDto;
import com.memecommerce.emotion.api.dto.EmojiRequestDto.ReplacePrimaryImageDto;
import java.util.List;
import java.util.stream.Stream;

public final class EmojiApiConverter {

  private EmojiApiConverter() {}

  public static CreateEmojiPackRequest toCreateRequest(String sub, CreateOneDto dto) {
    return CreateEmojiPackRequest.of(
        sub,
        dto.getName(),
        dto.getDescription(),
        dto.getIsDerivative(),
        toCreateImageRequests(dto.getCoverImage(), dto.getImages()),
        dto.getTags(),
        dto.getSaleStartAt(),
        dto.getSaleEndAt(),
        dto.getSearchable(),
        dto.getPrice()
    );
  }

  public static List<CreateEmojiImageRequest> toCreateImageRequests(
      List<ImageDto> imageDtoList
  ) {
    if (imageDtoList == null || imageDtoList.isEmpty()) {
      return List.of();
    }

    return imageDtoList.stream()
        .map(EmojiApiConverter::toCreateImageRequest)
        .toList();
  }

  private static List<CreateEmojiImageRequest> toCreateImageRequests(
      ImageDto coverImage, List<ImageDto> imageDtoList) {
    if (coverImage == null) {
      return List.of();
    }
    return Stream.concat(Stream.of(coverImage), imageDtoList == null ? Stream.empty() : imageDtoList.stream())
        .map(EmojiApiConverter::toCreateImageRequest)
        .toList();
  }

  public static GetEmojiPackRequest toGetRequest(String id, String sub, String role) {
    return GetEmojiPackRequest.of(id, sub, role);
  }

  public static List<PatchEmojiImageRequest> toPatchImageRequests(
      List<ImageDto> imageDtoList) {
    if (imageDtoList == null || imageDtoList.isEmpty()) return List.of();

    return imageDtoList.stream()
        .map(EmojiApiConverter::toPatchImageRequest)
        .toList();
  }

  public static PatchEmojiPackRequest toPatchRequest(
      String sub, String emojiId, PatchOneDto dto) {
    return PatchEmojiPackRequest.of(
        sub,
        emojiId,
        dto.getName(),
        dto.getDescription(),
        dto.getIsDerivative(),
        toPatchImageRequests(dto.getImages()),
        dto.getTags(),
        dto.getSaleStartAt(),
        dto.getSaleEndAt(),
        dto.getSearchable(),
        dto.getPrice()
    );
  }

  public static ApproveEmojiPackRequest toApproveRequest(
      String emojiId, String sub, ApprovePackDto dto) {
    return ApproveEmojiPackRequest.of(
        emojiId,
        sub,
        dto.getImages().stream()
            .map(EmojiApiConverter::toApproveImageRequest)
            .toList()
    );
  }

  public static SoftDeleteEmojiPackRequest toSoftDeleteRequest(
      String id, String sub, boolean flags) {
    return SoftDeleteEmojiPackRequest.of(id, sub, flags);
  }

  public static RefundEmojiPackRequest toRefundRequest(
      String id, String idempotencyKey, String sub, RefundOneDto dto){
    return RefundEmojiPackRequest.of(id, sub, idempotencyKey, dto.getReason(), dto.getRefundCode());
  }

  private static CreateEmojiImageRequest toCreateImageRequest(ImageDto imageDto) {
    return CreateEmojiImageRequest.of(
        imageDto.getSize(),
        imageDto.getMimeType(),
        imageDto.getFileKey(),
        imageDto.getOriginalFilename(),
        imageDto.getIsPrimary()
    );
  }

  public static PatchEmojiImageRequest toPatchImageRequest(ImageDto imageDto) {
    return PatchEmojiImageRequest.of(
        imageDto.getId(),
        imageDto.getSize(),
        imageDto.getMimeType(),
        imageDto.getFileKey(),
        imageDto.getOriginalFilename(),
        imageDto.getIsPrimary()
    );
  }

  public static PatchEmojiImageFileRequest toPatchImageFileRequest(
      String emojiId, String imageId, String sub, String role, ImageDto imageDto) {
    return PatchEmojiImageFileRequest.of(
        emojiId,
        imageId,
        sub,
        role,
        imageDto.getSize(),
        imageDto.getMimeType(),
        imageDto.getFileKey(),
        imageDto.getOriginalFilename(),
        imageDto.getIsPrimary()
    );
  }

  public static ReplacePrimaryEmojiImageRequest toReplacePrimaryEmojiImageRequest(
      String sub, String emojiPackId, ReplacePrimaryImageDto dto) {
    return ReplacePrimaryEmojiImageRequest.of(
        sub,
        emojiPackId,
        dto.getEmojiImageId(),
        dto.getReplacedEmojiImageId()
    );
  }

  private static ApproveEmojiPackImageDecision toApproveImageRequest(ApprovePackImageDto dto) {
    return ApproveEmojiPackImageDecision.of(
        dto.getId(),
        dto.getApprove(),
        dto.getRejectReason()
    );
  }
}

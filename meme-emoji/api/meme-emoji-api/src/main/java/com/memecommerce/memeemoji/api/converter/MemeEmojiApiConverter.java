package com.memecommerce.memeemoji.api.converter;

import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.CreateOneDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.CreateOneDto.ImageOneDto;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.request.ConfirmMemeEmojiPaymentRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.request.image.ImageOneRequest;
import java.util.List;

public class MemeEmojiApiConverter {
  public static CreateMemeEmojiDraftRequest toCreateDraftRequest(
      String sub, MemeEmojiRequestDto.CreateDraftOneDto dto) {
    return CreateMemeEmojiDraftRequest.of(
        sub, dto.getMemeId(), dto.getEmojiId(),
        dto.getName(), dto.getDescription(), dto.getDetails(),
        dto.getAmount(), dto.getPrice());
  }

  public static ApproveMemeEmojiDraftRequest toApproveDraftRequest(String sub, String id) {
    return ApproveMemeEmojiDraftRequest.of(sub, id);
  }

  public static RejectMemeEmojiDraftRequest toRejectDraftRequest(String sub, String id, String reason) {
    return RejectMemeEmojiDraftRequest.of(sub, id, reason);
  }

  public static ApproveMemeEmojiFinalRequest toApproveFinalRequest(String sub, String id) {
    return ApproveMemeEmojiFinalRequest.of(sub, id);
  }

  public static RejectMemeEmojiFinalRequest toRejectFinalRequest(String sub, String id, String reason) {
    return RejectMemeEmojiFinalRequest.of(sub, id, reason);
  }

  public static GetMemeEmojiRequest toGetRequest(String sub, String id) {
    return GetMemeEmojiRequest.of(sub, id);
  }

  public static ConfirmMemeEmojiPaymentRequest toConfirmPaymentRequest(
      String sub, String id, MemeEmojiRequestDto.ConfirmPaymentDto dto) {
    return ConfirmMemeEmojiPaymentRequest.of(
        sub,
        id,
        dto.getOrderId(),
        dto.getPaymentKey(),
        dto.getAmount(),
        dto.getIdempotencyKey(),
        dto.getCurrency());
  }

  public static SubmitMemeEmojiFinalsRequest toCreateRequest(String sub, String id, CreateOneDto dto) {
    return SubmitMemeEmojiFinalsRequest.of(sub, id, toImageRequests(dto.getImageOneDtoList()));
  }

  public static PatchMemeEmojiRequest toPatchRequest(
      String sub, String id, MemeEmojiRequestDto.PatchOneDto dto) {
    return PatchMemeEmojiRequest.of(
        sub,
        id,
        dto.getName(),
        dto.getDescription(),
        dto.getDetails(),
        toImageRequests(dto.getImageOneDtoList()));
  }

  private static List<ImageOneRequest> toImageRequests(List<ImageOneDto> imageOneDtoList) {
    return imageOneDtoList.stream().map(MemeEmojiApiConverter::toImageRequest).toList();
  }

  private static ImageOneRequest toImageRequest(ImageOneDto imageOneDto) {
    return ImageOneRequest.of(
        imageOneDto.getSize(),
        imageOneDto.getMimeType(),
        imageOneDto.getFileKey(),
        imageOneDto.getOriginalFilename(),
        imageOneDto.getIsPrimary());
  }

  public static DeleteMemeEmojiRequest toDeleteRequest(String id, String sub, boolean isDeleted){
    return DeleteMemeEmojiRequest.of(id, sub, isDeleted);
  }
}

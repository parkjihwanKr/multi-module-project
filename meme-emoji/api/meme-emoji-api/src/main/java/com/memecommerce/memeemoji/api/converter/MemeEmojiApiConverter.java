package com.memecommerce.memeemoji.api.converter;

import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.CreateOneDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.CreateOneDto.ImageOneDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.PatchImageDecisionDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.RefundOneDto;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiRequesterFinalRequest;
import java.math.BigDecimal;
import com.memecommerce.memeemoji.contract.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.FinalMemeEmojiImageDecisionRequest;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiFinalImageRequest;
import com.memecommerce.memeemoji.contract.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RefundMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.contract.usecase.request.image.ImageOneRequest;
import java.util.List;
import java.time.Instant;

public class MemeEmojiApiConverter {
  public static CreateMemeEmojiDraftRequest toCreateDraftRequest(
      String sub, String ownerNickname, MemeEmojiRequestDto.CreateDraftDto dto) {
    return CreateMemeEmojiDraftRequest.of(
        dto.getEmojiPackId(), dto.getMemeId(), sub, ownerNickname, dto.getDescription());
  }

  public static ApproveMemeEmojiDraftRequest toApproveDraftRequest(String sub, String id) {
    return ApproveMemeEmojiDraftRequest.of(sub, id);
  }

  public static RejectMemeEmojiDraftRequest toRejectDraftRequest(
      String sub, String id, String reason, String reasonDetails) {
    return RejectMemeEmojiDraftRequest.of(sub, id, reason, reasonDetails);
  }

  public static ApproveMemeEmojiFinalRequest toApproveFinalRequest(
      String sub, String id, MemeEmojiRequestDto.FinalReviewDto dto) {
    return ApproveMemeEmojiFinalRequest.of(sub, id, toFinalImageDecisionRequests(dto));
  }

  public static RejectMemeEmojiFinalRequest toRejectFinalRequest(
      String sub, String id, MemeEmojiRequestDto.FinalReviewDto dto) {
    return RejectMemeEmojiFinalRequest.of(sub, id, toFinalImageDecisionRequests(dto));
  }

  public static GetMemeEmojiRequest toGetRequest(String sub, String id) {
    return GetMemeEmojiRequest.of(sub, id);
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
        dto.getTags(),
        dto.getPrice(),
        dto.getSaleStartAt(),
        dto.getSaleEndAt(),
        dto.getSearchable());
  }

  public static PatchMemeEmojiFinalImageRequest toPatchFinalImageRequest(
      String sub, String id, String imageId, PatchImageDecisionDto dto) {
    return PatchMemeEmojiFinalImageRequest.of(
        sub,
        id,
        imageId,
        dto.getFileId(),
        dto.getBucket(),
        dto.getKey(),
        dto.getContentType(),
        dto.getSize(),
        dto.getPrimary());
  }

  private static List<ImageOneRequest> toImageRequests(List<ImageOneDto> imageOneDtoList) {
    return imageOneDtoList.stream().map(MemeEmojiApiConverter::toImageRequest).toList();
  }

  public static ApproveMemeEmojiRequesterFinalRequest toApproveRequesterFinalRequest(
      String sub, String id, MemeEmojiRequestDto.RequesterFinalReviewDto dto) {
    return ApproveMemeEmojiRequesterFinalRequest.of(
        sub, id, dto.getName(), dto.getDescription(), Instant.parse(dto.getSaleStartAt()),
        Instant.parse(dto.getSaleEndAt()), new BigDecimal(dto.getPrice()), dto.getTags(),
        dto.getImageDecisions().stream()
            .map(MemeEmojiApiConverter::toFinalImageDecisionRequest)
            .toList());
  }

  private static ImageOneRequest toImageRequest(ImageOneDto imageOneDto) {
    return ImageOneRequest.of(
        imageOneDto.getSize(),
        imageOneDto.getMimeType(),
        imageOneDto.getFileKey(),
        imageOneDto.getOriginalFilename(),
        imageOneDto.getIsPrimary());
  }

  private static List<FinalMemeEmojiImageDecisionRequest> toFinalImageDecisionRequests(
      MemeEmojiRequestDto.FinalReviewDto dto) {
    return dto.getImageDecisions().stream()
        .map(MemeEmojiApiConverter::toFinalImageDecisionRequest)
        .toList();
  }

  private static FinalMemeEmojiImageDecisionRequest toFinalImageDecisionRequest(
      MemeEmojiRequestDto.FinalImageDecisionDto dto) {
    return FinalMemeEmojiImageDecisionRequest.of(
        dto.getImageId(),
        dto.getApprove(),
        dto.getRejectReason());
  }

  public static DeleteMemeEmojiRequest toDeleteRequest(String id, String sub, boolean isDeleted){
    return DeleteMemeEmojiRequest.of(id, sub, isDeleted);
  }

  public static RefundMemeEmojiRequest toRefundRequest(
      String sub, String id, String idempotencyKey, RefundOneDto dto){
    return RefundMemeEmojiRequest.of(
        id,
        sub,
        dto.getRefundCode(),
        idempotencyKey,
        dto.getReason());
  }
}

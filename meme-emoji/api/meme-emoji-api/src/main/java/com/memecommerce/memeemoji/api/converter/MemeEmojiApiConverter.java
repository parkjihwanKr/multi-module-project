package com.memecommerce.memeemoji.api.converter;

import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.CreateOneDto;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto.CreateOneDto.ImageOneDto;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.image.ImageOneRequest;
import java.util.List;

public class MemeEmojiApiConverter {
  public static CreateMemeEmojiDraftRequest toCreateDraftRequest(
      String sub, MemeEmojiRequestDto.CreateDraftOneDto dto) {
    // 1) draft 생성 요청 DTO를 usecase request로 변환
    return CreateMemeEmojiDraftRequest.of(
        sub, dto.getMemeId(), dto.getEmojiId(),
        dto.getName(), dto.getDescription(), dto.getDetails());
  }

  public static ApproveMemeEmojiDraftRequest toApproveRequest(String sub, String id) {
    // 1) 승인 요청 파라미터를 usecase request로 변환
    return ApproveMemeEmojiDraftRequest.of(sub, id);
  }

  public static RejectMemeEmojiDraftRequest toRejectRequest(String sub, String id, String reason) {
    // 1) 거절 요청 파라미터를 usecase request로 변환
    return RejectMemeEmojiDraftRequest.of(sub, id, reason);
  }

  public static GetMemeEmojiRequest toGetRequest(String sub, String id) {
    // 1) 상세 조회 파라미터를 usecase request로 변환
    return GetMemeEmojiRequest.of(sub, id);
  }

  public static CreateMemeEmojiRequest toCreateRequest(String sub, String id, CreateOneDto dto) {
    // 1) 생성 DTO 내부 이미지 목록을 usecase request 형식으로 변환
    return CreateMemeEmojiRequest.of(sub, id, toImageRequests(dto.getImageOneDtoList()));
  }

  private static List<ImageOneRequest> toImageRequests(List<ImageOneDto> imageOneDtoList) {
    // 1) 이미지 DTO 리스트를 request 리스트로 변환
    return imageOneDtoList.stream()
        .map(MemeEmojiApiConverter::toImageRequest)
        .toList();
  }

  private static ImageOneRequest toImageRequest(ImageOneDto imageOneDto) {
    // 1) 단건 이미지 DTO를 request 모델로 변환
    return ImageOneRequest.of(
        imageOneDto.getSize(),
        imageOneDto.getMimeType(),
        imageOneDto.getFileKey(),
        imageOneDto.getOriginalFilename(),
        imageOneDto.getIsPrimary());
  }
}

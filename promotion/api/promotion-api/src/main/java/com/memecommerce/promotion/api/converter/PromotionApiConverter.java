package com.memecommerce.promotion.api.converter;

import com.memecommerce.promotion.api.dto.PromotionRequestDto.CompletePaymentDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.PatchDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RegisterDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RejectDto;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.CompletePromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;

public class PromotionApiConverter {
  private PromotionApiConverter(){}

  public static RegisterPromotionRequest toRegisterRequest(String sub, RegisterDto dto){
    return RegisterPromotionRequest.of(
        sub,
        dto.getProductId(),
        dto.getType(),
        dto.getTitle(),
        dto.getDescription(),
        dto.getPromotionFee(),
        dto.getStartAt(),
        dto.getEndAt());
  }

  public static PatchPromotionRequest toPatchRequest(String sub, String id, PatchDto dto){
    return PatchPromotionRequest.of(
        sub,
        id,
        dto.getStatus(),
        dto.getTitle(),
        dto.getDescription(),
        dto.getPromotionFee(),
        dto.getStartAt(),
        dto.getEndAt(),
        dto.getCancelReason());
  }

  public static RejectPromotionRequest toRejectRequest(String sub, String id, RejectDto dto){
    return RejectPromotionRequest.of(sub, id, dto.getCancelReason());
  }

  public static ApplyPromotionRequest toApplyRequest(String sub, String id, boolean flags){
    return ApplyPromotionRequest.of(sub, id, flags);
  }

  public static CompletePromotionPaymentRequest toCompletePaymentRequest(
      String sub,
      String id,
      CompletePaymentDto dto) {
    return CompletePromotionPaymentRequest.of(
        sub,
        id,
        dto == null ? null : dto.getPaymentKeyId());
  }

  public static SoftDeleteOrRestorePromotionRequest toSoftDeleteOrRestoreRequest(
      String sub, String id, boolean flags){
    return SoftDeleteOrRestorePromotionRequest.of(sub, id, flags);
  }
}

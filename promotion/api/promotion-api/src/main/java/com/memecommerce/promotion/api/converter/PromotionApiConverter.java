package com.memecommerce.promotion.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.ConfirmPaymentDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.PatchDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RegisterDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RejectDto;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.ConfirmPromotionPaymentRequest;
import com.memecommerce.promotion.port.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.port.usecase.request.GetPromotionSummaryPageRequest;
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

  public static ConfirmPromotionPaymentRequest toConfirmPaymentRequest(
      String sub,
      String id,
      ConfirmPaymentDto dto) {
    return ConfirmPromotionPaymentRequest.of(
        sub,
        id,
        dto.getPaymentKey(),
        dto.getAmount(),
        dto.getIdempotencyKey(),
        dto.getCurrency());
  }

  public static SoftDeleteOrRestorePromotionRequest toSoftDeleteOrRestoreRequest(
      String sub, String id, boolean flags){
    return SoftDeleteOrRestorePromotionRequest.of(sub, id, flags);
  }

  public static GetMyPromotionPageRequest toGetMyPromotionPageRequest(
      String sub, PageRequest pageRequest){
    return GetMyPromotionPageRequest.of(sub, pageRequest);
  }

  public static GetPromotionSummaryPageRequest toGetPromotionSummaryPageRequest(
      PageRequest pageRequest){
    return GetPromotionSummaryPageRequest.of(pageRequest);
  }
}

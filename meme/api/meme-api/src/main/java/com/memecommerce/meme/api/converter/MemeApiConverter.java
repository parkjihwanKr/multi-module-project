package com.memecommerce.meme.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.meme.api.dto.MemeRequestDto;
import com.memecommerce.meme.api.dto.MemeRequestDto.PatchDto;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;

public class MemeApiConverter {
  private MemeApiConverter(){}
  public static CreateMemeRequest toCreateRequest(
      String sub, MemeRequestDto.CreateDto dto){
    return CreateMemeRequest.of(
        sub, dto.getName(), dto.getDescription(),
        dto.getAllowDerivative(), dto.getAllowCommercialUse());
  }

  public static GetMemeListRequest toGetListRequest(
      String status,
      String order,
      PageRequest pageRequest,
      Boolean allowDerivative,
      Boolean allowCommercialUse){
    return GetMemeListRequest.of(
        status, order, pageRequest, allowDerivative, allowCommercialUse);
  }

  public static PatchMemeRequest toPatchRequest(
      String id, String sub, PatchDto dto){
    return PatchMemeRequest.of(id, sub, dto.getName(), dto.getDescription());
  }
}

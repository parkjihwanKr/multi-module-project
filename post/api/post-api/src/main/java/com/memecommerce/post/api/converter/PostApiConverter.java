package com.memecommerce.post.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.post.api.dto.PostRequestDto.CreateOneDto;
import com.memecommerce.post.api.dto.PostRequestDto.PatchImageDto;
import com.memecommerce.post.api.dto.PostRequestDto.PatchOneDto;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.request.GetPostRequest;
import com.memecommerce.post.port.usecase.request.PatchPostImageRequest;
import com.memecommerce.post.port.usecase.request.PatchPostRequest;
import com.memecommerce.post.port.usecase.request.SoftDeleteOrRestorePostRequest;

public final class PostApiConverter {
  private PostApiConverter() {}

  public static CreatePostRequest toCreateRequest(
      String sub, String role, CreateOneDto dto){
    return CreatePostRequest.of(
        sub,
        dto.getTitle(),
        dto.getContent(),
        dto.getType(),
        dto.getImageKeyList(),
        dto.getImages(),
        dto.getRepresentativeImageKey(),
        role,
        dto.getAccessLevel(),
        dto.isPinned());
  }

  public static GetPostRequest toGetPostRequest(
      String id, String sub, String role, PageRequest<G> commentPageRequest){
    return GetPostRequest.of(id, sub, role, commentPageRequest);
  }

  public static SoftDeleteOrRestorePostRequest toSoftDeleteOrRestorePostRequest(
      String sub, String id, boolean flags){
    return SoftDeleteOrRestorePostRequest.of(sub, id, flags);
  }

  public static PatchPostRequest toPatchRequest(
      String sub, String role, String id, PatchOneDto dto) {
    return PatchPostRequest.of(
        sub,
        role,
        id,
        dto.getTitle(),
        dto.getContent(),
        dto.getType(),
        dto.getImageKeyList(),
        dto.getImages(),
        dto.getRepresentativeImageKey(),
        dto.getAccessLevel(),
        dto.getPinned());
  }
  public static PatchPostImageRequest toPatchImageRequest(
      String sub, String role, String id, PatchImageDto dto) {
    return PatchPostImageRequest.of(
        sub,
        role,
        id,
        dto.getImageKeyList(),
        dto.getImages(),
        dto.getRepresentativeImageKey());
  }
}

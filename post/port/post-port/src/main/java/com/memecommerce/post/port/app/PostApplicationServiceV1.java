package com.memecommerce.post.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import com.memecommerce.post.port.usecase.request.GetPostRequest;
import com.memecommerce.post.port.usecase.request.GetPostSummaryPageRequest;
import com.memecommerce.post.port.usecase.request.PatchPostImageRequest;
import com.memecommerce.post.port.usecase.request.PatchPostRequest;
import com.memecommerce.post.port.usecase.request.SoftDeleteOrRestorePostRequest;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetPostSummaryPageResponse;
import com.memecommerce.post.port.usecase.response.GetPublicPostSummaryResponse;
import com.memecommerce.post.port.usecase.response.PatchPostImageResponse;
import com.memecommerce.post.port.usecase.response.PatchPostResponse;
import java.util.List;

public interface PostApplicationServiceV1 {
  // 게시글 생성
  CreatePostResponse create(CreatePostRequest request);
  // 게시판 상세 조회
  GetPostResponse get(GetPostRequest request);
  // 메인 페이지 - 전체 게시판 요약 리스트 정보 - item : 10개
  List<GetPublicPostSummaryResponse> getSummaryList();
  // 권한에 따른 게시판 종류 선택 시,
  // 'public', 'user', 'seller', 'admin'에 따른 게시글 요약 페이지
  PageResult<GetPostSummaryPageResponse> getSummaryPage(
      GetPostSummaryPageRequest pageRequest);
  // 게시글 softDelete/restore
  void softDeleteOrRestore(SoftDeleteOrRestorePostRequest request);
  // 게시글 수정
  PatchPostResponse patch(PatchPostRequest request);
  PatchPostImageResponse patchImage(PatchPostImageRequest request);
}

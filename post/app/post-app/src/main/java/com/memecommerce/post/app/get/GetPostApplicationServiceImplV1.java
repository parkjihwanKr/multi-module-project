package com.memecommerce.post.app.get;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.app.GetPostApplicationServiceV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import com.memecommerce.post.port.usecase.request.GetPostRequest;
import com.memecommerce.post.port.usecase.request.GetPostSummaryPageRequest;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetPostSummaryPageResponse;
import com.memecommerce.post.port.usecase.response.GetPublicPostSummaryResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetPostApplicationServiceImplV1 implements GetPostApplicationServiceV1 {

  private final PostQueryServiceV1 queryService;
  private final PostPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public GetPostResponse get(GetPostRequest request) {
    // 1) 게시글 단건 조회
    Post post = queryService.get(request.getId());

    // 2) 공개 게시글이 아닌 경우 사용자 식별 정보 기반으로 조회 권한 검증
    if (!PostAccessLevel.PUBLIC.equals(post.getAccessLevel())) {
      UserIdentitySnapshot userIdentitySnapshot =
          userQueryOutboundPort.getIdentitySnapshot(request.getSub());

      // 3) 게시글 접근 레벨과 사용자 역할을 기준으로 조회 가능 여부 검증
      policies.validateGet(post.getAccessLevel(), userIdentitySnapshot.getRole());
    }

    // 4) 조회된 게시글을 응답 객체로 변환
    return GetPostResponse.from(post);
  }

  @Override
  public List<GetPublicPostSummaryResponse> getSummaryList() {
    // 1) 공개 게시글 요약 목록 조회
    List<Post> posts = queryService.getPublicList();

    // 2) 게시글 목록을 공개 요약 응답 목록으로 변환
    return posts.stream()
        .map(GetPublicPostSummaryResponse::from)
        .toList();
  }

  @Override
  public PageResult<GetPostSummaryPageResponse> getSummaryPage(
      GetPostSummaryPageRequest request) {
    // 1) 페이지 요청 객체를 조회 Query로 변환 후 요약 게시글 페이지 조회
    PageResult<Post> postPageResult =
        queryService.getSummarized(GetSummarizedPostPageQuery.from(request));

    // 2) 조회된 게시글 페이지 결과를 요약 응답 페이지로 변환
    return GetPostSummaryPageResponse.listOf(
        postPageResult.getItems(),
        postPageResult.getNextCursor(),
        postPageResult.isHasMore());
  }
}
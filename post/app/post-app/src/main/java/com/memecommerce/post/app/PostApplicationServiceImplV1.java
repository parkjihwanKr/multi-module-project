package com.memecommerce.post.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.app.PatchPostApplicationServiceV1;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.app.CreatePostApplicationServiceV1;
import com.memecommerce.post.port.app.GetPostApplicationServiceV1;
import com.memecommerce.post.port.app.SoftDeleteOrRestorePostApplicationServiceV1;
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
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostApplicationServiceImplV1 implements PostApplicationServiceV1 {
  private final CreatePostApplicationServiceV1 createApplicationService;
  private final GetPostApplicationServiceV1 getApplicationService;
  private final SoftDeleteOrRestorePostApplicationServiceV1 softDeleteOrRestoreApplicationService;
  private final PatchPostApplicationServiceV1 patchPostApplicationService;

  @Override
  public CreatePostResponse create(CreatePostRequest request) {
    return createApplicationService.create(request);
  }

  @Override
  public GetPostResponse get(GetPostRequest request){
    return getApplicationService.get(request);
  }

  @Override
  public List<GetPublicPostSummaryResponse> getSummaryList() {
    return getApplicationService.getSummaryList();
  }

  @Override
  public PageResult<GetPostSummaryPageResponse> getSummaryPage(
      GetPostSummaryPageRequest pageRequest) {
    return getApplicationService.getSummaryPage(pageRequest);
  }

  @Override
  public void softDeleteOrRestore(SoftDeleteOrRestorePostRequest request) {
    softDeleteOrRestoreApplicationService.softDeleteOrRestore(request);
  }

  @Override
  public PatchPostResponse patch(PatchPostRequest request){
    return patchPostApplicationService.patch(request);
  }

  @Override
  public PatchPostImageResponse patchImage(PatchPostImageRequest request) {
    return patchPostApplicationService.patchImage(request);
  }
}

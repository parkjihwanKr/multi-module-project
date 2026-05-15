package com.memecommerce.post.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.usecase.request.GetPostRequest;
import com.memecommerce.post.port.usecase.request.GetPostSummaryPageRequest;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.port.usecase.response.GetPostSummaryPageResponse;
import com.memecommerce.post.port.usecase.response.GetPublicPostSummaryResponse;
import java.util.List;

public interface GetPostApplicationServiceV1 {
  GetPostResponse get(GetPostRequest request);
  List<GetPublicPostSummaryResponse> getSummaryList();
  PageResult<GetPostSummaryPageResponse> getSummaryPage(
      GetPostSummaryPageRequest request);
}

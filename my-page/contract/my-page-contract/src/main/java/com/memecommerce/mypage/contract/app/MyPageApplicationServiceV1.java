package com.memecommerce.mypage.contract.app;

import com.memecommerce.mypage.contract.usecase.request.GetMyPageRequest;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse;

public interface MyPageApplicationServiceV1 {
  GetMyPageResponse getMyPage(GetMyPageRequest request);
}

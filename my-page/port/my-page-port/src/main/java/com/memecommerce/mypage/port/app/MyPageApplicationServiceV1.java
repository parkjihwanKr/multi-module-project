package com.memecommerce.mypage.port.app;

import com.memecommerce.mypage.port.usecase.request.GetMyPageRequest;
import com.memecommerce.mypage.port.usecase.response.GetMyPageResponse;

public interface MyPageApplicationServiceV1 {
  GetMyPageResponse getMyPage(GetMyPageRequest request);
}

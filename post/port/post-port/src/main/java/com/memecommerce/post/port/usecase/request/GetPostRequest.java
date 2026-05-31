package com.memecommerce.post.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPostRequest {

  private final String id;
  private final String sub;
  private final String role;
  private final PageRequest<G> commentPageRequest;

  @Builder
  private GetPostRequest(String id, String sub, String role, PageRequest<G> commentPageRequest) {
    this.id = id;
    this.sub = sub;
    this.role = role;
    this.commentPageRequest =
        commentPageRequest == null
            ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
            : commentPageRequest;
  }

  public static GetPostRequest of(
      String id, String sub, String role, PageRequest<G> commentPageRequest) {
    return GetPostRequest.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .commentPageRequest(commentPageRequest)
        .build();
  }
}

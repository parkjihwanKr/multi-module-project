package com.memecommerce.post.infra.validator;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import com.memecommerce.post.port.usecase.query.GetSummarizedPostPageQuery;
import java.time.Instant;

public class PostValidator {
  public void validCreate(Post post) {
    if (post == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);

    requireNonBlank(post.getId());
    requireNonBlank(post.getUserSub());
    requireNonBlank(post.getTitle());
    requireNonBlank(post.getContent());
    requireNonBlank(post.getType());
    if (post.getStatus() == null || post.getAccessLevel() == null) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
    if (post.getRepresentativeImageKey() != null
        && (post.getImageKeyList() == null
            || !post.getImageKeyList().contains(post.getRepresentativeImageKey()))) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
    if (post.getCreatedAt() == null || post.getUpdatedAt() == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
  }

  public void validateGetById(String id) {
    requireNonBlank(id);
  }

  public void validateGetSummarizedPage(GetSummarizedPostPageQuery query) {
    if (query == null || query.getPageRequest() == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);

    if (query.isMine()) {
      requireNonBlank(query.getOwnerSub());
    }
  }

  public void validSoftDeleteOrRestore(SoftDeleteOrRestoreCommand command, Instant now) {
    if (command == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    if (now == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    requireNonBlank(command.getId());
    requireNonBlank(command.getSub());
  }

  public void validPatch(PatchPostCommand command, Instant now){
    if (command == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    if (now == null)
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    requireNonBlank(command.getId());
    requireNonBlank(command.getUserSub());
  }

  private static void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
  }
}

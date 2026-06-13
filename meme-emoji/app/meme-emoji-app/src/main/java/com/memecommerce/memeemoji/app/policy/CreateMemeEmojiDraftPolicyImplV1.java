package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.policy.CreateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.port.usecase.request.CreateMemeEmojiDraftRequest;
import java.time.Instant;

public class CreateMemeEmojiDraftPolicyImplV1 implements CreateMemeEmojiDraftPolicy {

  @Override
  public void validateCanCreateDraft(
      boolean isAdmin,
      boolean isDerivative,
      CreateMemeEmojiDraftRequest request,
      Instant now
  ) {
    if (isAdmin) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }
    if (!isDerivative) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.DERIVATIVE_NOT_ALLOWED);
    }
    if (request == null || now == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "request/now");
    }
    if (!request.getSaleEndAt().isAfter(request.getSaleStartAt())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS,
          "saleEndAt must be after saleStartAt");
    }
    if (request.getSaleEndAt().isBefore(now)) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS,
          "saleEndAt must not be in the past");
    }
    if (request.getTags() == null || request.getTags().isEmpty()) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "tags");
    }
    if (request.getSearchable() == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "searchable");
    }
  }
}

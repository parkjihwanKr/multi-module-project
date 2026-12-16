package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByAdminPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByRequesterPolicy;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.get.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.patch.PatchMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.refund.RefundMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.softdelete.SoftDeleteMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.update.ModerateMemeEmojiDraftPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiPoliciesImplV1 implements MemeEmojiPolicies {
  private final ApproveMemeEmojiDraftPolicy approveDraft;
  private final RejectMemeEmojiDraftPolicy rejectDraft;
  private final CreateMemeEmojiPolicy create;
  private final ApproveMemeEmojiFinalByRequesterPolicy approveFinalByRequester;
  private final ApproveMemeEmojiFinalByAdminPolicy approveFinalByAdmin;
  private final RejectMemeEmojiFinalPolicy rejectFinal;
  private final GetMemeEmojiPolicy get;
  private final ModerateMemeEmojiDraftPolicy moderateDraft;
  private final PatchMemeEmojiPolicy patch;
  private final SoftDeleteMemeEmojiPolicy softDelete;
  private final RefundMemeEmojiPolicy refund;

  @Override
  public ApproveMemeEmojiDraftPolicy approveDraft() {
    return approveDraft;
  }

  @Override
  public RejectMemeEmojiDraftPolicy rejectDraft() {
    return rejectDraft;
  }

  @Override
  public CreateMemeEmojiPolicy create() {
    return create;
  }

  @Override
  public ApproveMemeEmojiFinalByRequesterPolicy approveFinalByRequester() {
    return approveFinalByRequester;
  }

  @Override
  public ApproveMemeEmojiFinalByAdminPolicy approveFinalByAdmin() {
    return approveFinalByAdmin;
  }

  @Override
  public RejectMemeEmojiFinalPolicy rejectFinal() {
    return rejectFinal;
  }

  @Override
  public GetMemeEmojiPolicy get() {
    return get;
  }

  @Override
  public ModerateMemeEmojiDraftPolicy moderateDraft() {
    return moderateDraft;
  }

  @Override
  public PatchMemeEmojiPolicy patch() {
    return patch;
  }

  @Override
  public SoftDeleteMemeEmojiPolicy softDelete() {
    return softDelete;
  }

  @Override
  public RefundMemeEmojiPolicy refund() {
    return refund;
  }
}

package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.policy.ApproveMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.policy.ApproveMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.policy.ConfirmPaymentPolicy;
import com.memecommerce.memeemoji.policy.CreateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.policy.CreateMemeEmojiPolicy;
import com.memecommerce.memeemoji.policy.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.policy.ModerateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.policy.PatchMemeEmojiPolicy;
import com.memecommerce.memeemoji.policy.RejectMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.policy.RejectMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.policy.SoftDeleteMemeEmojiPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiPoliciesImplV1 implements MemeEmojiPolicies {
  private final CreateMemeEmojiDraftPolicy createDraft;
  private final ApproveMemeEmojiDraftPolicy approveDraft;
  private final RejectMemeEmojiDraftPolicy rejectDraft;
  private final CreateMemeEmojiPolicy create;
  private final ApproveMemeEmojiFinalPolicy approveFinal;
  private final RejectMemeEmojiFinalPolicy rejectFinal;
  private final GetMemeEmojiPolicy get;
  private final ModerateMemeEmojiDraftPolicy moderateDraft;
  private final PatchMemeEmojiPolicy patch;
  private final SoftDeleteMemeEmojiPolicy softDelete;
  private final ConfirmPaymentPolicy confirmPayment;

  @Override
  public CreateMemeEmojiDraftPolicy createDraft() {
    return createDraft;
  }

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
  public ApproveMemeEmojiFinalPolicy approveFinal() {
    return approveFinal;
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
  public ConfirmPaymentPolicy confirmPayment() {
    return confirmPayment;
  }
}

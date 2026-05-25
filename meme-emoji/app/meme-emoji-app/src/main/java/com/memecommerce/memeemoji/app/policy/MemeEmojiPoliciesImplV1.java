package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.port.policy.ApproveMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.port.policy.ConfirmPaymentPolicy;
import com.memecommerce.memeemoji.port.policy.CreateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.port.policy.CreateMemeEmojiPolicy;
import com.memecommerce.memeemoji.port.policy.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.port.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.port.policy.ModerateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.port.policy.PatchMemeEmojiPolicy;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.port.policy.RejectMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.port.policy.SoftDeleteMemeEmojiPolicy;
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

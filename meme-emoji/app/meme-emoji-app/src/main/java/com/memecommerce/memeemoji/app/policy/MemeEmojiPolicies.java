package com.memecommerce.memeemoji.app.policy;

import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.create.CreateMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.get.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.patch.PatchMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.refund.RefundMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiDraftPolicy;
import com.memecommerce.memeemoji.app.policy.reject.RejectMemeEmojiFinalPolicy;
import com.memecommerce.memeemoji.app.policy.softdelete.SoftDeleteMemeEmojiPolicy;
import com.memecommerce.memeemoji.app.policy.update.ModerateMemeEmojiDraftPolicy;

public interface MemeEmojiPolicies {
  CreateMemeEmojiDraftPolicy createDraft();
  ApproveMemeEmojiDraftPolicy approveDraft();
  RejectMemeEmojiDraftPolicy rejectDraft();
  CreateMemeEmojiPolicy create();
  ApproveMemeEmojiFinalPolicy approveFinal();
  RejectMemeEmojiFinalPolicy rejectFinal();
  GetMemeEmojiPolicy get();
  ModerateMemeEmojiDraftPolicy moderateDraft();
  PatchMemeEmojiPolicy patch();
  SoftDeleteMemeEmojiPolicy softDelete();
  RefundMemeEmojiPolicy refund();
}

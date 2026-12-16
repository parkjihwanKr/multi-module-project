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

public interface MemeEmojiPolicies {
  ApproveMemeEmojiDraftPolicy approveDraft();
  RejectMemeEmojiDraftPolicy rejectDraft();
  CreateMemeEmojiPolicy create();
  ApproveMemeEmojiFinalByRequesterPolicy approveFinalByRequester();
  ApproveMemeEmojiFinalByAdminPolicy approveFinalByAdmin();
  RejectMemeEmojiFinalPolicy rejectFinal();
  GetMemeEmojiPolicy get();
  ModerateMemeEmojiDraftPolicy moderateDraft();
  PatchMemeEmojiPolicy patch();
  SoftDeleteMemeEmojiPolicy softDelete();
  RefundMemeEmojiPolicy refund();
}

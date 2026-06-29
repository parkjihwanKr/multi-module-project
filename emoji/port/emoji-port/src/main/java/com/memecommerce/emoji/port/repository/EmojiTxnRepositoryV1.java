package com.memecommerce.emoji.port.repository;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.RefundEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import java.time.Instant;

public interface EmojiTxnRepositoryV1 {
  void create(EmojiPack emojiPack, String catalogPayload, Instant now);
  PatchEmojiPackTxnResult patch(PatchEmojiPackTxnCommand command, Instant now);
  ApproveEmojiTxnResult approve(ApproveEmojiPackCommand command, Instant now);
  EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now);
  EmojiImageRef replacePrimaryImage(ReplacePrimaryEmojiImageCommand command, Instant now);
  void softDelete(SoftDeleteEmojiPackTxnCommand command, Instant now);
  void restore(SoftDeleteEmojiPackTxnCommand command, Instant now);
  EmojiPack refund(RefundEmojiCommand command, Instant now);
}

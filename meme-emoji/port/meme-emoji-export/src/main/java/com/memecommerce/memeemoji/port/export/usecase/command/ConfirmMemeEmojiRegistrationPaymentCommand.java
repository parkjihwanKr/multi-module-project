package com.memecommerce.memeemoji.port.export.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class ConfirmMemeEmojiRegistrationPaymentCommand {
  private final String memeEmojiId;

  private ConfirmMemeEmojiRegistrationPaymentCommand(String memeEmojiId) {
    this.memeEmojiId = ValidationAssert.requireNonBlank("memeEmojiId", memeEmojiId);
  }

  public static ConfirmMemeEmojiRegistrationPaymentCommand of(String memeEmojiId) {
    return new ConfirmMemeEmojiRegistrationPaymentCommand(memeEmojiId);
  }
}

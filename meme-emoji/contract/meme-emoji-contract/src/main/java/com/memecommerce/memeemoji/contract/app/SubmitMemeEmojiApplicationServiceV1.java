package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.contract.usecase.response.SubmitMemeEmojiFinalsResponse;

public interface SubmitMemeEmojiApplicationServiceV1 {
  SubmitMemeEmojiFinalsResponse submitFinals(SubmitMemeEmojiFinalsRequest request);
}

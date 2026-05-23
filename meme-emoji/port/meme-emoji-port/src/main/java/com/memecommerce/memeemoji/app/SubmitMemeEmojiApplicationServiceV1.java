package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.usecase.response.SubmitMemeEmojiFinalsResponse;

public interface SubmitMemeEmojiApplicationServiceV1 {
  SubmitMemeEmojiFinalsResponse submitFinals(SubmitMemeEmojiFinalsRequest request);
}

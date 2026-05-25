package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.SubmitMemeEmojiFinalsRequest;
import com.memecommerce.memeemoji.port.usecase.response.SubmitMemeEmojiFinalsResponse;

public interface SubmitMemeEmojiApplicationServiceV1 {
  SubmitMemeEmojiFinalsResponse submitFinals(SubmitMemeEmojiFinalsRequest request);
}

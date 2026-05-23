package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.DeleteMemeEmojiRequest;

public interface DeleteMemeEmojiApplicationServiceV1 {
  void softDeleteOrRestore(DeleteMemeEmojiRequest request);
}

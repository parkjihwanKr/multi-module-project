package com.memecommerce.memeemoji.port.app;

import com.memecommerce.memeemoji.port.usecase.request.DeleteMemeEmojiRequest;

public interface DeleteMemeEmojiApplicationServiceV1 {
  void softDeleteOrRestore(DeleteMemeEmojiRequest request);
}

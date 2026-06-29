package com.memecommerce.memeemoji.contract.app;

import com.memecommerce.memeemoji.contract.usecase.request.DeleteMemeEmojiRequest;

public interface DeleteMemeEmojiApplicationServiceV1 {
  void softDeleteOrRestore(DeleteMemeEmojiRequest request);
}

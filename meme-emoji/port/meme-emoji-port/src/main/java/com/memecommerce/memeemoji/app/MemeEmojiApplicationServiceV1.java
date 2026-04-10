package com.memecommerce.memeemoji.app;

import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiResponse;

public interface MemeEmojiApplicationServiceV1 {
  CreateMemeEmojiResponse create(CreateMemeEmojiRequest request);
  ApproveMemeEmojiResponse approve(ApproveMemeEmojiRequest request);
  RejectMemeEmojiResponse reject(RejectMemeEmojiRequest request);
}

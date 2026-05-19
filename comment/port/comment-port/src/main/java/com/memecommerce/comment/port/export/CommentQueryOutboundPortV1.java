package com.memecommerce.comment.port.export;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;

public interface CommentQueryOutboundPortV1 {
  CommentSnapshot getSnapshotById(String id);
}

package com.memecommerce.comment.port.export;

import com.memecommerce.comment.port.snapshot.CommentSnapshot;

public interface CommentQueryOutboundPortV1 {
  CommentSnapshot getSnapshotById(String id);
}

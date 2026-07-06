package com.memecommerce.comment.port.export.service;

import com.memecommerce.comment.port.export.snapshot.CommentSnapshot;

public interface CommentQueryOutboundPortV1 {
  CommentSnapshot getSnapshotById(String id);
}

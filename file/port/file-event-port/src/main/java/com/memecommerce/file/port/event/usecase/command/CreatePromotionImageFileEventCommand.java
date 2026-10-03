package com.memecommerce.file.port.event.usecase.command;

public record CreatePromotionImageFileEventCommand(
    String userSub, String pubId, String nickname, String fileKey, String contentType, long size) {}

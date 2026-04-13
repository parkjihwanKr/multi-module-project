package com.memecommerce.memeemoji.infra.mapper;

public record MemeEmojiUpdateExpression(
    String updateExpression,
    String conditionExpression) {}

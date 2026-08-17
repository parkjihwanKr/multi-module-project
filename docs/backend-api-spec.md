# Backend API Specification v2

Generated v2: 2026-07-06

Method order per module: `POST`, `GET`, `PATCH`, `DELETE`.

## cart

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/carts/items` | Body `CartRequestDto.CreateOneDto`; app `CartApiConverter.toCreateItemRequest(...)` | `StandardResponse<CreateCartItemResponse>` | Create cart item |
| GET | `/v1/carts/summary` | Query `cursor,size`; app `CartApiConverter.toGetSummaryPageRequest(...)` | `StandardResponse<PageResult<GetCartSummaryPageResponse>>` | Query: `cursor`, `size` |
| PATCH | `/v1/carts/items/{id}/quantity` | Path `id` + body `CartRequestDto.PatchQuantityDto`; app `CartApiConverter.toPatchItemQuantityRequest(...)` | `StandardResponse<PatchCartItemQuantityResponse>` | Patch item quantity |
| DELETE | `/v1/carts/items` | Body `CartRequestDto.DeletedListDto`; app `CartApiConverter.toHardDeleteRequest(...)` | `204 No Content` | Delete cart item |

## commerce-catalog

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| GET | `/v1/commerce-catalogs` | Query `type,status,cursor,size`; app `CommerceCatalogApiConverter.toGetSummaryRequest(...)` | `StandardResponse<PageResult<GetCommerceCatalogSummaryResponse>>` | Public route. Query: `type`, optional `status` (default `ON_SALE`), `cursor`, `size` |
| GET | `/v1/commerce-catalogs/my` | JWT auth sub + query `type,status,cursor,size`; app `CommerceCatalogApiConverter.toGetSummaryRequest(...)` | `StandardResponse<PageResult<GetCommerceCatalogSummaryResponse>>` | JWT-required route; only returns the caller's catalog. |
| GET | `/v1/commerce-catalogs/emoji-items/my` | Auth sub + query `cursor,size`; app `CommerceCatalogApiConverter.toGetEmojiItemSummaryRequest(...)` | `StandardResponse<PageResult<GetEmojiItemSummaryResponse>>` | Query: `cursor`, `size` |
| GET | `/v1/commerce-catalogs/search` | Query `q,type,category,tags,minPrice,maxPrice,sort,limit,nextToken` | `StandardResponse<PageResult<SearchCatalogsResponse>>` | `q` is the keyword; `type` is `PRODUCT`, `EMOJI`, or `MEME_EMOJI`; use `nextToken` while `hasMore` is true. |

## comment

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/posts/{postId}/comments` | Path `postId` + body `CommentRequestDto.CreateOneDto`; app `CommentApiConverter.toCreateRequest(...)` | `StandardResponse<CreateCommentResponse>` | Create comment |
| POST | `/v1/comments/{commentId}/replies` | Path `commentId` + body `ReplyRequestDto.CreateOneDto`; app `CommentApiConverter.toCreateReplyRequest(...)` | `StandardResponse<CreateReplyResponse>` | Create reply |
| GET | `/v1/comments` | Query `postId,cursor,size`; app `CommentApiConverter.toGetPageRequest(...)` | `StandardResponse<PageResult<GetCommentPageResponse>>` | Query: `postId`, pagination params. Response item exposes `replyCount` and `reactionCount`; reaction detail/summary is not embedded. Use `/v1/reactions/summary` with `targetType=COMMENT` to view reactions. |
| GET | `/v1/comments/{commentId}/replies` | Path `commentId` + query `cursor,size`; app `CommentApiConverter.toGetReplyPageRequest(...)` | `StandardResponse<PageResult<GetReplyPageResponse>>` | Query: pagination params. Response item exposes `replyCount` and `reactionCount`; reaction detail/summary is not embedded. Use `/v1/reactions/summary` with `targetType=COMMENT` to view reactions. |
| PATCH | `/v1/comments/{id}` | Path `id` + body `CommentRequestDto.PatchOneDto`; app `CommentApiConverter.toPatchRequest(...)` | `StandardResponse<PatchCommentResponse>` | Patch comment |
| PATCH | `/v1/comments/{commentId}/replies/{id}` | Path `commentId,id` + body `ReplyRequestDto.PatchOneDto`; app `CommentApiConverter.toPatchReplyRequest(...)` | `StandardResponse<PatchReplyResponse>` | Patch reply |
| PATCH | `/v1/comments/{id}/soft-delete` | Path `id` + auth sub; app `CommentApiConverter.toSoftDeleteRequest(...)` | `StandardResponse<Void>` | Soft delete comment |
| PATCH | `/v1/comments/{commentId}/replies/{id}/soft-delete` | Path `commentId,id` + auth sub; app `CommentApiConverter.toSoftDeleteReplyRequest(...)` | `StandardResponse<Void>` | Soft delete reply |
| DELETE | `/v1/comments/{id}` | Path `id` + auth sub; app `CommentApiConverter.toHardDeleteRequest(...)` | `StandardResponse<Void>` | Hard delete comment |
| DELETE | `/v1/comments/{commentId}/replies/{id}` | Path `commentId,id` + auth sub; app `CommentApiConverter.toHardDeleteReplyRequest(...)` | `StandardResponse<Void>` | Hard delete reply |

## emoji

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/emojis` | Body `EmojiRequestDto.CreateOneDto`; app `EmojiApiConverter.toCreateRequest(...)` | `StandardResponse<CreateEmojiPackResponse>` | Create emoji pack |
| GET | `/v1/emojis/{id}` | Path `id` + optional auth; app `EmojiApiConverter.toGetRequest(...)` | `StandardResponse<GetEmojiPackResponse>` | Get emoji pack |
| GET | `/v1/emojis/summarized` | Query `cursor,size,sort,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetSummarizedEmojiPackResponse>>` | Query: `cursor`, `size`, `sort`, `status`, `mine` |
| GET | `/v1/emojis/health` | No request body | `StandardResponse<Map<String,Object>>` | Health check |
| PATCH | `/v1/emojis/{id}` | Path `id` + body `EmojiRequestDto.PatchOneDto`; app `EmojiApiConverter.toPatchRequest(...)` | `StandardResponse<PatchEmojiResponse>` | Patch emoji pack |
| PATCH | `/v1/emojis/{id}/images/{emojiImageId}` | Path `id,emojiImageId` + body `EmojiRequestDto.ImageDto`; app `EmojiApiConverter.toPatchImageFileRequest(...)` | `StandardResponse<PatchEmojiImageResponse>` | Patch emoji image |
| PATCH | `/v1/emojis/{id}/primary-image` | Path `id` + body `EmojiRequestDto.ReplacePrimaryImageDto`; app `EmojiApiConverter.toReplacePrimaryEmojiImageRequest(...)` | `StandardResponse<ReplacePrimaryEmojiImageResponse>` | Replace primary image |
| PATCH | `/v1/emojis/{id}/approve` | Path `id` + body `EmojiRequestDto.ApprovePackDto`; app `EmojiApiConverter.toApproveRequest(...)` | `StandardResponse<ApproveEmojiPackResponse>` | Approve emoji pack |
| PATCH | `/v1/emojis/{id}/restore` | Path `id` + auth sub; app `EmojiApiConverter.toSoftDeleteRequest(..., false)` | `204 No Content` | Restore emoji pack |
| PATCH | `/v1/emojis/{id}/soft-delete` | Path `id` + auth sub; app `EmojiApiConverter.toSoftDeleteRequest(..., true)` | `204 No Content` | Soft delete emoji pack |

## file

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/uploads/presign` | Body `FileRequestDto.PresignDto`; service presign command | `StandardResponse<FileView>` | Presign upload |

## meme

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/memes` | Body `MemeRequestDto.CreateDto`; app `MemeApiConverter.toCreateRequest(...)` | `StandardResponse<CreateMemeResponse>` | Create meme. Handler comment currently says `/v1/memes/{id}` |
| GET | `/v1/memes` | Query `status,order,cursor,size`; app `MemeApiConverter.toGetListRequest(...)` | `StandardResponse<PageResult<GetMemeListResponse>>` | Query: `status`, `order`, `cursor`, `size` |
| GET | `/v1/memes/health` | No request body | `StandardResponse<Map<String,Object>>` | Health check |
| PATCH | `/v1/memes/{id}` | Path `id` + body `MemeRequestDto.PatchDto`; app `MemeApiConverter.toPatchRequest(...)` | `StandardResponse<PatchMemeResponse>` | Patch meme |
| PATCH | `/v1/memes/{id}/restore` | Path `id` + auth sub; restore request built in handler/app | `204 No Content` | Restore meme |
| DELETE | `/v1/memes/{id}` | Path `id` + auth sub; soft-delete request built in handler/app | `204 No Content` | Soft delete meme. Handler comment still says `PATCH /v1/memes/{id}/soft-delete`; CFN RouteKey is `DELETE /v1/memes/{id}`. |

## meme-emoji

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/meme-emojis/drafts` | Body `MemeEmojiRequestDto.CreateDraftOneDto`; app `MemeEmojiApiConverter.toCreateDraftRequest(...)` | `StandardResponse<CreateMemeEmojiDraftResponse>` | Create draft |
| GET | `/v1/meme-emojis/{id}` | Path `id` + optional auth; app `MemeEmojiApiConverter.toGetRequest(...)` | `StandardResponse<GetMemeEmojiResponse>` | Get meme emoji |
| GET | `/v1/meme-emojis/summarized` | Query `cursor,size,sort,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetMemeEmojiSummaryResponse>>` | Query: `cursor`, `size`, `sort`, `status`, `mine` |
| PATCH | `/v1/meme-emojis/{id}` | Path `id` + body `MemeEmojiRequestDto.PatchOneDto`; app `MemeEmojiApiConverter.toPatchRequest(...)` | `StandardResponse<PatchMemeEmojiResponse>` | Patch meme emoji |
| PATCH | `/v1/meme-emojis/{id}/finals` | Path `id` + body `MemeEmojiRequestDto.CreateOneDto`; app `MemeEmojiApiConverter.toCreateRequest(...)` | `StandardResponse<SubmitMemeEmojiFinalsResponse>` | Submit final |
| PATCH | `/v1/meme-emojis/drafts/{id}/approve` | Path `id` + auth sub; app `MemeEmojiApiConverter.toApproveDraftRequest(...)` | `StandardResponse<ApproveMemeEmojiDraftResponse>` | Approve draft |
| PATCH | `/v1/meme-emojis/drafts/{id}/reject` | Path `id` + body `MemeEmojiRequestDto.RejectOneDto`; app `MemeEmojiApiConverter.toRejectDraftRequest(...)` | `StandardResponse<RejectMemeEmojiDraftResponse>` | Reject draft |
| PATCH | `/v1/meme-emojis/{id}/final` | Path `id` + body `MemeEmojiRequestDto.FinalReviewDto`; app `MemeEmojiApiConverter.toApproveFinalRequest(...)` | `StandardResponse<ApproveMemeEmojiFinalResponse>` | Approve final |
| PATCH | `/v1/meme-emojis/{id}/final/reject` | Path `id` + body `MemeEmojiRequestDto.FinalReviewDto`; app `MemeEmojiApiConverter.toRejectFinalRequest(...)` | `StandardResponse<RejectMemeEmojiFinalResponse>` | Reject final |
| PATCH | `/v1/meme-emojis/{id}/restore` | Path `id` + auth sub; app `MemeEmojiApiConverter.toDeleteRequest(..., false)` | `204 No Content` | Restore meme emoji |
| PATCH | `/v1/meme-emojis/{id}/refund` | Header `Idempotency-Key` + path `id` + body `MemeEmojiRequestDto.RefundOneDto`; app `MemeEmojiApiConverter.toRefundRequest(...)` | `StandardResponse<RefundMemeEmojiResponse>` | Refund meme emoji |
| DELETE | `/v1/meme-emojis/{id}` | Path `id` + auth sub; app `MemeEmojiApiConverter.toDeleteRequest(..., true)` | `204 No Content` | Soft delete meme emoji |

## my-page

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| GET | `/v1/my-page` | Auth sub; app `GetMyPageRequest.builder().sub(...)` | `StandardResponse<GetMyPageResponse>` | Get my-page summary |

## notification

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/notifications/broadcasts` | Body `NotificationRequestDto.SendBroadcastDto`; app `NotificationApiConverter.toSendBroadcastRequest(...)` | `StandardResponse<SendBroadcastResponse>` | Send broadcast notification |
| GET | `/v1/notifications/health` | No request body | `StandardResponse<Map<String,Object>>` | Health check |
| GET | `/v1/notifications/{id}` | Path `id` + auth sub; app `NotificationApiConverter.toGetRequest(...)` | `StandardResponse<GetNotificationResponse>` | Get notification |
| GET | `/v1/notifications/me` | Auth sub + query `cursor,size`; app `NotificationApiConverter.toGetMyPageRequest(...)` | `StandardResponse<PageResult<GetNotificationResponse>>` | Query: `cursor`, `size` |
| DELETE | `/v1/notifications` | Body `NotificationRequestDto.DeleteDto`; app `NotificationApiConverter.toDeleteRequest(...)` | `StandardResponse<Void>` | Delete notification |

## order

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/orders/prepare` | Header `Idempotency-Key` + body `OrderRequestDto.PrepareDto`; app `OrderApiConverter.toPrepareRequest(...)` | `StandardResponse<PrepareOrderResponse>` | Prepare order |
| POST | `/v1/orders/from-cart` | Header `Idempotency-Key` + body `OrderRequestDto.CreateFromCartDto`; app `OrderApiConverter.toCreateFromCartRequest(...)` | `StandardResponse<CreateOrderFromCartResponse>` | Create order from cart |
| GET | `/v1/orders/health` | No request body | `StandardResponse<Map<String,Object>>` | Health check |
| GET | `/v1/orders/{id}` | Path `id` + auth sub; app `OrderApiConverter.toGetRequest(...)` | `StandardResponse<GetOrderResponse>` | Get order |
| GET | `/v1/orders/me` | Auth sub + query `cursor,size,status,type`; app `OrderApiConverter.toGetMyOrderPageRequest(...)` | `StandardResponse<PageResult<GetMyOrderResponse>>` | Query: `cursor`, `size`, `status`, `type` |
| GET | `/v1/orders/summarized` | Auth sub + query `cursor,size,status,type`; app `OrderApiConverter.toGetMyItemOrderPageRequest(...)` | `StandardResponse<PageResult<GetMyItemOrderResponse>>` | Query: `cursor`, `size`, `status`, `type` |
| PATCH | `/v1/orders/{orderId}/cancel` | Path `orderId` + body `OrderRequestDto.CancelOneDto`; app `OrderApiConverter.toCancelRequest(...)` | `StandardResponse<CancelOrderResponse>` | Cancel order |
| PATCH | `/v1/orders/{orderId}/refund` | Path `orderId` + body `OrderRequestDto.RefundDto`; app `OrderApiConverter.toRefundOrderCommand(...)` | `StandardResponse<RefundOrderResponse>` | Refund order |
| PATCH | `/v1/orders/{id}/restore` | Path `id` + auth sub; app `OrderApiConverter.toDeleteRestoreRequest(..., false)` | `204 No Content` | Restore order |
| PATCH | `/v1/orders/{id}/soft-delete` | Path `id` + auth sub; app `OrderApiConverter.toDeleteRestoreRequest(..., true)` | `204 No Content` | Soft delete order |

## payment

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/payments/confirm` | Body `PaymentRequestDto.ConfirmDto`; app `PaymentApiConverter.toConfirmOrderRequest(...)` | `StandardResponse<ConfirmOrderPaymentResponse>` | Confirm order payment |

## post

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/posts` | Body `PostRequestDto.CreateOneDto`; app `PostApiConverter.toCreateRequest(...)` | `StandardResponse<CreatePostResponse>` | Create post |
| GET | `/v1/posts/{id}` | Path `id` + optional auth; app `PostApiConverter.toGetPostRequest(...)` | `StandardResponse<GetPostResponse>` | Get post. Response exposes `commentCount` and `reactionCount` only; comments and reaction detail/summary are not embedded. Use `/v1/comments?postId=...` and `/v1/reactions/summary?targetType=POST&targetId=...`. |
| GET | `/v1/posts/summarized` | Query `cursor,size,sort,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetPostSummaryPageResponse>>` | Query: `cursor`, `size`, `sort`, `status`, `mine`. Response item exposes `commentCount` and `reactionCount` only; no embedded `reactionSummaries`. |
| GET | `/v1/posts/public` | No body; public summary list request built in handler/app | `StandardResponse<List<GetPublicPostSummaryResponse>>` | Handler comment currently says `/v1/posts/public-summary-list` |
| PATCH | `/v1/posts/{id}` | Path `id` + body `PostRequestDto.PatchOneDto`; app `PostApiConverter.toPatchRequest(...)` | `StandardResponse<PatchPostResponse>` | Patch post |
| PATCH | `/v1/posts/{id}/images` | Path `id` + body `PostRequestDto.PatchImageDto`; app `PostApiConverter.toPatchImageRequest(...)` | `StandardResponse<PatchPostImageResponse>` | Patch post images |
| PATCH | `/v1/posts/{id}/restore` | Path `id` + auth sub; app `PostApiConverter.toSoftDeleteOrRestorePostRequest(..., false)` | `204 No Content` | Restore post |
| PATCH | `/v1/posts/{id}/soft-delete` | Path `id` + auth sub; app `PostApiConverter.toSoftDeleteOrRestorePostRequest(..., true)` | `204 No Content` | Soft delete post |

## product

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/products/drafts` | Body `ProductRequestDto.CreateDraftDto`; app `ProductApiConverter.toCreateRequest(...)` | `StandardResponse<CreateProductDraftResponse>` | Create product draft |
| GET | `/v1/products/health` | No request body | `StandardResponse<Map<String,Object>>` | Health check |
| GET | `/v1/products/{id}` | Path `id` + optional auth; app `ProductApiConverter.toGetDetailsRequest(...)` | `StandardResponse<GetProductResponse>` | Get product details |
| GET | `/v1/products/summarized` | Query `cursor,size,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetProductSummaryResponse>>` | Query: `cursor`, `size`, `status`, `mine` |
| GET | `/v1/products/name/duplicate` | Query `productName`; service availability check | `StandardResponse<String>` | Query: `productName` |
| PATCH | `/v1/products/{id}` | Path `id` + body `ProductRequestDto.PatchOneDto`; app `ProductApiConverter.toPatchRequest(...)` | `StandardResponse<PatchProductResponse>` | Patch product |
| PATCH | `/v1/products/{id}/tags` | Path `id` + body `ProductRequestDto.PatchTagsDto`; app `ProductApiConverter.toPatchTagsRequest(...)` | `StandardResponse<PatchProductTagsResponse>` | Patch product tags |
| PATCH | `/v1/products/{id}/approve` | Path `id` + auth sub; app `ProductApiConverter.toApproveRejectRequest(..., approve)` | `StandardResponse<ApproveRejectProductResponse>` | Approve product |
| PATCH | `/v1/products/{id}/reject` | Path `id` + auth sub; app `ProductApiConverter.toApproveRejectRequest(..., reject)` | `StandardResponse<ApproveRejectProductResponse>` | Reject product |
| PATCH | `/v1/products/{id}/soft-delete` | Path `id` + auth sub; app `ProductApiConverter.toDeleteRequest(..., true)` | `204 No Content` | Soft delete product |
| PATCH | `/v1/products/{id}/restore` | Path `id` + auth sub; app `ProductApiConverter.toDeleteRequest(..., false)` | `204 No Content` | Restore product |

## promotion

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/promotions` | Body `PromotionRequestDto.RegisterDto`; app `PromotionApiConverter.toRegisterRequest(...)` | `StandardResponse<RegisterPromotionResponse>` | Register promotion |
| GET | `/v1/promotions/period` | Query `type,startAt,endAt`; app `PromotionApiConverter.toGetPromotionRegistrationPeriodRequest(...)` | `StandardResponse<GetPromotionRegistrationPeriodResponse>` | Query: `type`, `startAt`, `endAt` |
| GET | `/v1/promotions` | Query `size,cursor`; app `PromotionApiConverter.toGetPromotionSummaryPageRequest(...)` | `StandardResponse<PageResult<GetPromotionSummaryResponse>>` | Query: `size`, `cursor` |
| GET | `/v1/promotions/my` | Auth sub + query `size,status,displayAt`; app `PromotionApiConverter.toGetMyPromotionPageRequest(...)` | `StandardResponse<PageResult<GetMyPromotionResponse>>` | Query: `size`, `status`, `displayAt` |
| GET | `/v1/promotions/{id}` | Path `id`; get promotion request built in handler/app | `StandardResponse<GetPromotionResponse>` | Get promotion |
| GET | `/v1/promotions/{id}/performance` | Auth sub + path `id`; app `PromotionApiConverter.toGetPerformanceRequest(...)` | `StandardResponse<GetPromotionPerformanceResponse>` | Get promotion performance |
| PATCH | `/v1/promotions/{id}` | Path `id` + body `PromotionRequestDto.PatchDto`; app `PromotionApiConverter.toPatchRequest(...)` | `StandardResponse<PatchPromotionResponse>` | Patch promotion |
| PATCH | `/v1/promotions/{id}/apply` | Path `id` + auth sub; app `PromotionApiConverter.toApplyRequest(...)` | `StandardResponse<PatchPromotionResponse>` | Apply promotion |
| PATCH | `/v1/promotions/{id}/reject` | Path `id` + body `PromotionRequestDto.RejectDto`; app `PromotionApiConverter.toRejectRequest(...)` | `StandardResponse<PatchPromotionResponse>` | Reject promotion |
| PATCH | `/v1/promotions/{id}/refund` | Path `id` + body `PromotionRequestDto.RefundDto`; app `PromotionApiConverter.toRefundRequest(...)` | `StandardResponse<RefundPromotionResponse>` | Refund promotion |
| PATCH | `/v1/promotions/{id}/restore` | Path `id` + auth sub; app `PromotionApiConverter.toSoftDeleteOrRestoreRequest(..., false)` | `StandardResponse<Void>` | Restore promotion |
| PATCH | `/v1/promotions/{id}/soft-delete` | Path `id` + auth sub; app `PromotionApiConverter.toSoftDeleteOrRestoreRequest(..., true)` | `StandardResponse<Void>` | Soft delete promotion |

## reaction

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/reactions` | Body `ReactionRequestDto.CreateOneDto`; app `ReactionApiConverter.toCreateRequest(...)` | `StandardResponse<CreateReactionResponse>` | Create reaction |
| GET | `/v1/reactions/summary` | Query `targetType,targetId,emojiType,sort,cursor,size`; app `ReactionApiConverter.toGetSummaryPageRequest(...)` | `StandardResponse<PageResult<GetReactionSummaryPageResponse>>` | Query: `targetType`, `targetId`, `emojiType`, `sort`. Dedicated reaction view API for post/comment targets; use `targetType=POST` or `targetType=COMMENT` with `targetId`. |
| DELETE | `/v1/reactions/{id}` | Path `id` + auth sub; app `ReactionApiConverter.toCancelRequest(...)` | `204 No Content` | Cancel reaction |

## user

| Method | Path | Request | Response | Notes |
|---|---|---|---|---|
| POST | `/v1/auth/logout` | Cookie `sessionId`; app `AuthApplicationServiceV1.logout(sessionId)` | `204 No Content` with session cookie deletion | Logout |
| POST | `/v1/auth/refresh` | Cookie `sessionId`; app `UserApiConverter.toRefreshRequest(...)` | `StandardResponse<RefreshResponse>` with refreshed session cookie | Refresh session |
| GET | `/v1/auth/callback` | Query callback params; app `UserApiConverter.toAuthCallbackRequest(...)` | `302 Redirect` with session cookie | Cognito auth callback |
| GET | `/v1/auth/login` | Query `provider`; builds Cognito Hosted UI authorize URL | `302 Redirect` | Hosted UI login redirect |
| GET | `/v1/users/me` | Auth sub; service get-my-info request | `StandardResponse<GetUserResponse>` | Get my info |
| GET | `/v1/users/health` | No request body | `StandardResponse<Map<String,Object>>` | Health check |
| PATCH | `/v1/users/me` | Auth sub + body `UserRequestDto.PatchOneDto`; app `UserApiConverter.toPatchRequest(...)` | `StandardResponse<PatchUserResponse>` | Patch my info |
| PATCH | `/v1/users/{id}` | Path `id` + query `nickname` + auth sub; app `UserApiConverter.checkNicknameRequest(...)` | `StandardResponse<CheckNicknameResponse>` | Check nickname availability for user |
| PATCH | `/v1/users/role` | Auth sub + body `UserRequestDto.PatchRoleDto`; app `UserApiConverter.toPatchRoleCommand(...)` | `StandardResponse<PatchRoleResponse>` | Patch role |
| PATCH | `/v1/users/softDelete` | Auth sub; app `UserApiConverter.toSoftDeleteOrRestoreRequest(..., true)` | `204 No Content` | Soft delete user |
| PATCH | `/v1/users/restore` | Auth sub; app `UserApiConverter.toSoftDeleteOrRestoreRequest(..., false)` | `204 No Content` | Restore user |

## Excluded Non-HTTP Handlers

These handlers were found under backend adapters/triggers but are not API Gateway HTTP routes, so they are excluded from the API tables.

| Module | Handler category |
|---|---|
| commerce-catalog | outbox stream, outbox consumer |
| comment | reaction cleanup stream |
| file | file outbox stream, file outbox consumer |
| notification | notification outbox stream, notification outbox consumer |
| order | order outbox stream, order outbox consumer |
| payment | payment outbox stream, payment outbox consumer |
| product | product draft created stream, product draft created consumer |
| promotion | schedule/performance/cleanup batch handlers, promotion outbox stream, promotion outbox consumer |
| reaction | comment reaction cleanup consumer |
| user | Cognito user-pool trigger handlers |

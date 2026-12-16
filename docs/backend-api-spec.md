# Backend API 명세서

1. 해당 명세서는 내림차순으로 정렬되어있습니다.
2. 레거시 API를 포함하고 있습니다.
3. AI가 작성한 v2 버전이라 추가 확인 후, v3으로 변경합니다.
4. StandardResponse에 대한 초기 설명은 아래와 같습니다.
5. StandardResponse 성공
```json
{
  "statusCode": 200,
  "ok":true,
  "data":{},
  "message": "성공"
}
```
6. StandardResponse 실패
```json
{
  "statusCode": 200,
  "ok":true,
  "data":{},
  "message": "실패"
}
```
## cart

[CloudFormation routes](../infra/cfn/cart/cart.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/carts/items` | Session | Body `CartRequestDto.CreateOneDto`; app `CartApiConverter.toCreateItemRequest(...)` | `StandardResponse<CreateCartItemResponse>` | Create cart item. [CreateCartItemHandler](../cart/adapters/lambda/src/main/java/com/memecommerce/cart/adapters/lambda/CreateCartItemHandler.java) |
| GET | `/v1/carts/summary` | Session | Query `cursor,size`; app `CartApiConverter.toGetSummaryPageRequest(...)` | `StandardResponse<PageResult<GetCartSummaryPageResponse>>` | Query: `cursor`, `size`. [GetCartSummaryPageHandler](../cart/adapters/lambda/src/main/java/com/memecommerce/cart/adapters/lambda/GetCartSummaryPageHandler.java) |
| DELETE | `/v1/carts/items` | Session | Body `CartRequestDto.DeletedListDto`; app `CartApiConverter.toHardDeleteRequest(...)` | `204 No Content` | Delete cart item. [HardDeleteCartHandler](../cart/adapters/lambda/src/main/java/com/memecommerce/cart/adapters/lambda/HardDeleteCartHandler.java) |

## chatbot

[CloudFormation routes](../infra/cfn/chatbot/chatbot.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/chatbots/support/messages` | None | Body `ChatbotRequestDto` with `message` and optional `mode` | `StandardResponse` with answer and sources | Support guide. Product search uses the catalog APIs. [CreateChatbotMessageHandler](../chatbot/adapters/lambda/src/main/java/com/memecommerce/chatbot/adapters/lambda/CreateChatbotMessageHandler.java) |

## comment

[CloudFormation routes](../infra/cfn/comment/comment.yml)

Catalog comment mappings are defined in this template. The post comment and reply routes under `/v1/posts/{postId}/comments` and `/v1/comments` are defined on the Comment HTTP API itself. Use that API's base URL or verify a separate custom-domain mapping in the environment.

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/catalog-comments/{commentId}/replies` | Session | Path `commentId` + body `CatalogCommentRequestDto.ReplyDto` | `StandardResponse` mutation result | Create a catalog reply. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| POST | `/v1/comments/{commentId}/replies` | Session | Path `commentId` + body `ReplyRequestDto.CreateOneDto`; app `CommentApiConverter.toCreateReplyRequest(...)` | `StandardResponse<CreateReplyResponse>` | Create reply. [CreateReplyHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CreateReplyHandler.java) |
| POST | `/v1/commerce-catalogs/{id}/comments` | Session | Path `id` + body `CatalogCommentRequestDto.CreateDto` | `StandardResponse` mutation result | Create a catalog comment. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| POST | `/v1/posts/{postId}/comments` | Session | Path `postId` + body `CommentRequestDto.CreateOneDto`; app `CommentApiConverter.toCreateRequest(...)` | `StandardResponse<CreateCommentResponse>` | Create comment. [CreateCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CreateCommentHandler.java) |
| GET | `/v1/catalog-comment-policy` | None | — | `StandardResponse<CatalogCommentPolicyResponse>` | Catalog comment policy. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| GET | `/v1/catalog-comments/me` | Session | — | `StandardResponse` with `authorKey` | Authenticated comment identity. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| GET | `/v1/catalog-comments/{commentId}/replies` | None | Path `commentId` + query `cursor,size` | `StandardResponse` paged result | Catalog comment replies. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| GET | `/v1/comments` | Session | Query `postId,cursor,size`; app `CommentApiConverter.toGetPageRequest(...)` | `StandardResponse<PageResult<GetCommentPageResponse>>` | Query: `postId`, pagination params. Response item exposes `replyCount` and `reactionCount`; reaction detail/summary is not embedded. Use `/v1/reactions/summary` with `targetType=COMMENT` to view reactions. [GetCommentPageHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/GetCommentPageHandler.java) |
| GET | `/v1/comments/{commentId}/replies` | Session | Path `commentId` + query `cursor,size`; app `CommentApiConverter.toGetReplyPageRequest(...)` | `StandardResponse<PageResult<GetReplyPageResponse>>` | Query: pagination params. Response item exposes `replyCount` and `reactionCount`; reaction detail/summary is not embedded. Use `/v1/reactions/summary` with `targetType=COMMENT` to view reactions. [GetReplyPageHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/GetReplyPageHandler.java) |
| GET | `/v1/commerce-catalogs/{id}/comments` | None | Path `id` + query `cursor,size` | `StandardResponse` paged result | Catalog comments. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| PATCH | `/v1/catalog-comments/{id}` | Session | Path `id` + body `CatalogCommentRequestDto.PatchDto` | `StandardResponse` mutation result | Edit a catalog comment. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| PATCH | `/v1/catalog-comments/{id}/hide` | Session | Path `id` | `StandardResponse` mutation result | Hide a catalog comment. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| PATCH | `/v1/catalog-comments/{id}/restore` | Session | Path `id` | `StandardResponse` mutation result | Restore a catalog comment. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| PATCH | `/v1/comments/{commentId}/replies/{id}` | Session | Path `commentId,id` + body `ReplyRequestDto.PatchOneDto`; app `CommentApiConverter.toPatchReplyRequest(...)` | `StandardResponse<PatchReplyResponse>` | Patch reply. [PatchReplyHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/PatchReplyHandler.java) |
| PATCH | `/v1/comments/{commentId}/replies/{id}/soft-delete` | Session | Path `commentId,id` + auth sub; app `CommentApiConverter.toSoftDeleteReplyRequest(...)` | `StandardResponse<Void>` | Soft delete reply. [SoftDeleteReplyHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/SoftDeleteReplyHandler.java) |
| PATCH | `/v1/comments/{id}` | Session | Path `id` + body `CommentRequestDto.PatchOneDto`; app `CommentApiConverter.toPatchRequest(...)` | `StandardResponse<PatchCommentResponse>` | Patch comment. [PatchCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/PatchCommentHandler.java) |
| PATCH | `/v1/comments/{id}/soft-delete` | Session | Path `id` + auth sub; app `CommentApiConverter.toSoftDeleteRequest(...)` | `StandardResponse<Void>` | Soft delete comment. [SoftDeleteCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/SoftDeleteCommentHandler.java) |
| DELETE | `/v1/catalog-comments/{id}` | Session | Path `id` | `StandardResponse` mutation result | Delete a catalog comment. [CatalogCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/CatalogCommentHandler.java) |
| DELETE | `/v1/comments/{commentId}/replies/{id}` | Session | Path `commentId,id` + auth sub; app `CommentApiConverter.toHardDeleteReplyRequest(...)` | `StandardResponse<Void>` | Hard delete reply. [HardDeleteReplyHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/HardDeleteReplyHandler.java) |
| DELETE | `/v1/comments/{id}` | Session | Path `id` + auth sub; app `CommentApiConverter.toHardDeleteRequest(...)` | `StandardResponse<Void>` | Hard delete comment. [HardDeleteCommentHandler](../comment/adapters/lambda/src/main/java/com/memecommerce/comment/adapters/lambda/HardDeleteCommentHandler.java) |

## commerce-catalog

[CloudFormation routes](../infra/cfn/commercecatalog/commerce.catalog.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| GET | `/v1/commerce-catalogs` | None | Query `type,status,cursor,size`; app `CommerceCatalogApiConverter.toGetSummaryRequest(...)` | `StandardResponse<PageResult<GetCommerceCatalogSummaryResponse>>` | Public route. Query: `type`, optional `status` (default `ON_SALE`), `cursor`, `size`. [GetNoAuthCommerceCatalogSummaryPageHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/GetNoAuthCommerceCatalogSummaryPageHandler.java) |
| GET | `/v1/commerce-catalogs/health` | None | — | `StandardResponse<Map<String,Object>>` | Catalog health. [HealthCheckCommerceCatalogHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/HealthCheckCommerceCatalogHandler.java) |
| GET | `/v1/commerce-catalogs/my` | Session | Query `type,status,cursor,size` | `StandardResponse<PageResult<GetCommerceCatalogSummaryResponse>>` | Catalogs owned by the authenticated user. [GetCommerceCatalogSummaryPageHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/GetCommerceCatalogSummaryPageHandler.java) |
| GET | `/v1/commerce-catalogs/my/{id}` | Session | Path `id` | `StandardResponse<GetCommerceCatalogItemResponse>` or `204 No Content` | Owned catalog detail. [GetCommerceCatalogItemHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/GetCommerceCatalogItemHandler.java) |
| GET | `/v1/commerce-catalogs/name/duplicate` | Session | Query `name` | `StandardResponse` availability result | Catalog name availability. [CheckCommerceCatalogNameAvailabilityHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/CheckCommerceCatalogNameAvailabilityHandler.java) |
| GET | `/v1/commerce-catalogs/search` | None | Query `q,type,category,tags,minPrice,maxPrice,colors,sizes,sort,limit,nextToken` | `StandardResponse` paged result | Product-name search. Continue with `nextToken` when `hasMore` is true. Requires `UseBedrockSearch`. [SearchCommerceCatalogHandler](../commerce-catalog/adapters/lambda-search/src/main/java/com/memecommerce/commerce/catalog/adatpers/lambda/search/SearchCommerceCatalogHandler.java) |
| GET | `/v1/commerce-catalogs/search/recommendations` | None | Query `q` or structured `name,description`, plus catalog filters, `sort,limit,nextToken` | `StandardResponse` paged result | Semantic recommendations. Requires `UseBedrockSearch`. [SearchRecommendedCommerceCatalogPageHandler](../commerce-catalog/adapters/lambda-search/src/main/java/com/memecommerce/commerce/catalog/adatpers/lambda/search/SearchRecommendedCommerceCatalogPageHandler.java) |
| GET | `/v1/commerce-catalogs/{id}` | None | Path `id` | `StandardResponse<GetCommerceCatalogItemResponse>` or `204 No Content` | Public catalog detail. [GetNoAuthCommerceCatalogItemHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/GetNoAuthCommerceCatalogItemHandler.java) |
| PATCH | `/v1/commerce-catalogs/{id}/policy-violation` | Session | Path `id` | `StandardResponse` policy update result | Administrator only. [MarkCommerceCatalogPolicyViolationHandler](../commerce-catalog/adapters/lambda/src/main/java/com/memecommerce/commerce/catalog/adapters/lambda/MarkCommerceCatalogPolicyViolationHandler.java) |

## emoji

[CloudFormation routes](../infra/cfn/emoji/emoji.yml)

Emoji drafts are registered through the [File upload workflow](#file) using `EMOJI_DRAFT_CREATE`.

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| GET | `/v1/emojis/health` | None | No request body | `StandardResponse<Map<String,Object>>` | Health check. [HealthCheckEmojiHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/HealthCheckEmojiHandler.java) |
| GET | `/v1/emojis/summarized` | Session | Query `cursor,size,sort,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetSummarizedEmojiPackResponse>>` | Query: `cursor`, `size`, `sort`, `status`, `mine`. [GetEmojiPackSummaryPageHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/GetEmojiPackSummaryPageHandler.java) |
| GET | `/v1/emojis/{id}` | Session | Path `id`; app `EmojiApiConverter.toGetRequest(...)` | `StandardResponse<GetEmojiPackResponse>` | Get emoji pack. [GetEmojiPackHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/GetEmojiPackHandler.java) |
| PATCH | `/v1/emojis/{id}` | Session | Path `id` + body `EmojiRequestDto.PatchOneDto`; app `EmojiApiConverter.toPatchRequest(...)` | `StandardResponse<PatchEmojiResponse>` | Patch emoji pack. [PatchEmojiPackHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/PatchEmojiPackHandler.java) |
| PATCH | `/v1/emojis/{id}/approve` | Session | Path `id` + body `EmojiRequestDto.ApprovePackDto`; app `EmojiApiConverter.toApproveRequest(...)` | `StandardResponse<ApproveEmojiPackResponse>` | Approve emoji pack. [ApproveEmojiPackHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/ApproveEmojiPackHandler.java) |
| PATCH | `/v1/emojis/{id}/images/{emojiImageId}` | Session | Path `id,emojiImageId` + body `EmojiRequestDto.ImageDto`; app `EmojiApiConverter.toPatchImageFileRequest(...)` | `StandardResponse<PatchEmojiImageResponse>` | Patch emoji image. [PatchEmojiImageHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/PatchEmojiImageHandler.java) |
| PATCH | `/v1/emojis/{id}/primary-image` | Session | Path `id` + body `EmojiRequestDto.ReplacePrimaryImageDto`; app `EmojiApiConverter.toReplacePrimaryEmojiImageRequest(...)` | `StandardResponse<ReplacePrimaryEmojiImageResponse>` | Replace primary image. [ReplacePrimaryEmojiImageHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/ReplacePrimaryEmojiImageHandler.java) |
| PATCH | `/v1/emojis/{id}/refund` | Session | Path `id` + `Idempotency-Key` + body `EmojiRequestDto.RefundOneDto` | `StandardResponse<RefundEmojiPackResponse>` | Refund an emoji pack. [RefundEmojiPackHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/RefundEmojiPackHandler.java) |
| PATCH | `/v1/emojis/{id}/restore` | Session | Path `id` + auth sub; app `EmojiApiConverter.toSoftDeleteRequest(..., false)` | `204 No Content` | Restore emoji pack. [RestoreEmojiPackHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/RestoreEmojiPackHandler.java) |
| PATCH | `/v1/emojis/{id}/soft-delete` | Session | Path `id` + auth sub; app `EmojiApiConverter.toSoftDeleteRequest(..., true)` | `204 No Content` | Soft delete emoji pack. [SoftDeleteEmojiPackHandler](../emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/SoftDeleteEmojiPackHandler.java) |

## emoji-item-entitlement

[CloudFormation routes](../infra/cfn/emoji-item-entitlement/emoji-item-entitlement.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| GET | `/v1/my-emoji-items` | Session | Query `type,isDerivative,cursor,size` | `StandardResponse<PageResult<GetEmojiItemEntitlementSummaryPageResponse>>` | Purchased digital-item rights for the authenticated user. [GetEmojiItemEntitlementSummaryPageHandler](../emoji-item-entitlement/adapters/lambda/src/main/java/com/memecommerce/emoji/item/entitlement/adapters/lambda/GetEmojiItemEntitlementSummaryPageHandler.java) |

## file

[CloudFormation routes](../infra/cfn/file/file.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/uploads` | Session | Body `RegisterUploadedFilesRequestDto` | `StandardResponse<RegisterUploadedFilesResponseDto>` | Register objects uploaded to S3. [RegisterUploadedFilesHandler](../file/adapters/lambda-create/src/main/java/com/memecommerce/file/adapters/lambda/create/RegisterUploadedFilesHandler.java) |
| POST | `/v1/uploads/presign` | Session | Body `FileRequestDto.PresignDto` | `StandardResponse<PresignResponse>` | Issue S3 upload URLs. [UploadsPresignHandler](../file/adapters/lambda/src/main/java/com/memecommerce/file/adapters/lambda/UploadsPresignHandler.java) |

## meme

[CloudFormation routes](../infra/cfn/meme/meme.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/memes` | Session | Body `MemeRequestDto.CreateDto`; app `MemeApiConverter.toCreateRequest(...)` | `StandardResponse<CreateMemeResponse>` | Create meme. Handler comment currently says `/v1/memes/{id}`. [CreateMemeHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/CreateMemeHandler.java) |
| GET | `/v1/memes` | None | Query `status,order,cursor,size,allowDerivative,allowCommercialUse` | `StandardResponse<PageResult<GetMemeListResponse>>` | Public meme listing. [GetMemeListHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/GetMemeListHandler.java) |
| GET | `/v1/memes/duplicate` | Session | Query `name` | `StandardResponse` availability result | Meme name availability. [CheckMemeNameAvailabilityHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/CheckMemeNameAvailabilityHandler.java) |
| GET | `/v1/memes/health` | None | No request body | `StandardResponse<Map<String,Object>>` | Health check. [HealthCheckMemeHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/HealthCheckMemeHandler.java) |
| GET | `/v1/memes/{id}` | None | Path `id` | `StandardResponse<GetMemeResponse>` | Public meme detail. [GetMemeHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/GetMemeHandler.java) |
| PATCH | `/v1/memes/{id}` | Session | Path `id` + body `MemeRequestDto.PatchDto`; app `MemeApiConverter.toPatchRequest(...)` | `StandardResponse<PatchMemeResponse>` | Patch meme. [PatchMemeHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/PatchMemeHandler.java) |
| PATCH | `/v1/memes/{id}/restore` | Session | Path `id` + auth sub; restore request built in handler/app | `204 No Content` | Restore meme. [RestoreMemeHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/RestoreMemeHandler.java) |
| PATCH | `/v1/memes/{id}/soft-delete` | Session | Path `id` | `204 No Content` | Soft delete a meme. [SoftDeleteMemeHandler](../meme/adapters/lambda/src/main/java/com/memecommerce/meme/adapters/lambda/SoftDeleteMemeHandler.java) |

## meme-emoji

[CloudFormation routes](../infra/cfn/memeemoji/memeemoji.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/meme-emojis/drafts` | Session | Body `MemeEmojiRequestDto.CreateDraftOneDto`; app `MemeEmojiApiConverter.toCreateDraftRequest(...)` | `StandardResponse<CreateMemeEmojiDraftResponse>` | Create draft. [CreateMemeEmojiDraftHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/CreateMemeEmojiDraftHandler.java) |
| GET | `/v1/meme-emojis/health` | None | — | `StandardResponse` health result | Meme emoji health. [HealthCheckMemeEmojiHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/HealthCheckMemeEmojiHandler.java) |
| GET | `/v1/meme-emojis/summarized` | Session | Query `cursor,size,sort,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetMemeEmojiSummaryResponse>>` | Query: `cursor`, `size`, `sort`, `status`, `mine`. [GetMemeEmojiSummaryPageHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/GetMemeEmojiSummaryPageHandler.java) |
| GET | `/v1/meme-emojis/{id}` | Session | Path `id`; app `MemeEmojiApiConverter.toGetRequest(...)` | `StandardResponse<GetMemeEmojiResponse>` | Get meme emoji. [GetMemeEmojiHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/GetMemeEmojiHandler.java) |
| PATCH | `/v1/meme-emojis/drafts/{id}/approve` | Session | Path `id` + auth sub; app `MemeEmojiApiConverter.toApproveDraftRequest(...)` | `StandardResponse<ApproveMemeEmojiDraftResponse>` | Approve draft. [ApproveMemeEmojiDraftHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/ApproveMemeEmojiDraftHandler.java) |
| PATCH | `/v1/meme-emojis/drafts/{id}/reject` | Session | Path `id` + body `MemeEmojiRequestDto.RejectOneDto`; app `MemeEmojiApiConverter.toRejectDraftRequest(...)` | `StandardResponse<RejectMemeEmojiDraftResponse>` | Reject draft. [RejectMemeEmojiDraftHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/RejectMemeEmojiDraftHandler.java) |
| PATCH | `/v1/meme-emojis/{id}` | Session | Path `id` + body `MemeEmojiRequestDto.PatchOneDto`; app `MemeEmojiApiConverter.toPatchRequest(...)` | `StandardResponse<PatchMemeEmojiResponse>` | Patch meme emoji. [PatchMemeEmojiHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/PatchMemeEmojiHandler.java) |
| PATCH | `/v1/meme-emojis/{id}/approval-requests` | Session | Path `id` + body `MemeEmojiRequestDto.RequesterFinalReviewDto` | `StandardResponse` review result | Requester final review. [ApproveMemeEmojiRequesterHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/ApproveMemeEmojiRequesterHandler.java) |
| PATCH | `/v1/meme-emojis/{id}/final` | Session | Path `id` + body `MemeEmojiRequestDto.FinalReviewDto`; app `MemeEmojiApiConverter.toApproveFinalRequest(...)` | `StandardResponse<ApproveMemeEmojiFinalResponse>` | Approve final. [ApproveMemeEmojiFinalHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/ApproveMemeEmojiFinalHandler.java) |
| PATCH | `/v1/meme-emojis/{id}/final/reject` | Session | Path `id` + body `MemeEmojiRequestDto.FinalReviewDto`; app `MemeEmojiApiConverter.toRejectFinalRequest(...)` | `StandardResponse<RejectMemeEmojiFinalResponse>` | Reject final. [RejectMemeEmojiFinalHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/RejectMemeEmojiFinalHandler.java) |
| PATCH | `/v1/meme-emojis/{id}/finals` | Session | Path `id` + body `MemeEmojiRequestDto.CreateOneDto`; app `MemeEmojiApiConverter.toCreateRequest(...)` | `StandardResponse<SubmitMemeEmojiFinalsResponse>` | Submit final. [SubmitMemeEmojiFinalHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/SubmitMemeEmojiFinalHandler.java) |
| PATCH | `/v1/meme-emojis/{id}/refund` | Session | Header `Idempotency-Key` + path `id` + body `MemeEmojiRequestDto.RefundOneDto`; app `MemeEmojiApiConverter.toRefundRequest(...)` | `StandardResponse<RefundMemeEmojiResponse>` | Refund meme emoji. [RefundMemeEmojiHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/RefundMemeEmojiHandler.java) |
| PATCH | `/v1/meme-emojis/{id}/restore` | Session | Path `id` + auth sub; app `MemeEmojiApiConverter.toDeleteRequest(..., false)` | `204 No Content` | Restore meme emoji. [RestoreMemeEmojiHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/RestoreMemeEmojiHandler.java) |
| DELETE | `/v1/meme-emojis/{id}` | Session | Path `id` + auth sub; app `MemeEmojiApiConverter.toDeleteRequest(..., true)` | `204 No Content` | Soft delete meme emoji. [SoftDeleteMemeEmojiHandler](../meme-emoji/adapters/lambda/src/main/java/com/memecommerce/memeemoji/adapters/lambda/SoftDeleteMemeEmojiHandler.java) |

## my-page

[CloudFormation routes](../infra/cfn/mypage/mypage.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| GET | `/v1/my-page` | Session | Auth sub; app `GetMyPageRequest.builder().sub(...)` | `StandardResponse<GetMyPageResponse>` | Get my-page summary. [GetMyPageHandler](../my-page/adapters/lambda/src/main/java/com/memecommerce/mypage/adapters/lambda/GetMyPageHandler.java) |

## notification

[CloudFormation routes](../infra/cfn/notification/notification.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/notifications/broadcasts` | Session | Body `NotificationRequestDto.SendBroadcastDto`; app `NotificationApiConverter.toSendBroadcastRequest(...)` | `StandardResponse<SendBroadcastResponse>` | Send broadcast notification. [SendBroadcastNotificationHandler](../notification/adapters/lambda/src/main/java/com/memecommerce/notification/adapters/lambda/SendBroadcastNotificationHandler.java) |
| GET | `/v1/notifications/health` | None | No request body | `StandardResponse<Map<String,Object>>` | Health check. [HealthCheckNotificationHandler](../notification/adapters/lambda/src/main/java/com/memecommerce/notification/adapters/lambda/HealthCheckNotificationHandler.java) |
| GET | `/v1/notifications/me` | Session | Auth sub + query `cursor,size`; app `NotificationApiConverter.toGetMyPageRequest(...)` | `StandardResponse<PageResult<GetNotificationResponse>>` | Query: `cursor`, `size`. [GetNotificationSummaryPageHandler](../notification/adapters/lambda/src/main/java/com/memecommerce/notification/adapters/lambda/GetNotificationSummaryPageHandler.java) |
| GET | `/v1/notifications/{id}` | Session | Path `id` + auth sub; app `NotificationApiConverter.toGetRequest(...)` | `StandardResponse<GetNotificationResponse>` | Get notification. [GetNotificationHandler](../notification/adapters/lambda/src/main/java/com/memecommerce/notification/adapters/lambda/GetNotificationHandler.java) |
| PATCH | `/v1/notifications/read` | Session | Body `NotificationRequestDto.MarkReadListDto` | `StandardResponse<Void>` | Mark notifications as read. [MarkNotificationReadHandler](../notification/adapters/lambda/src/main/java/com/memecommerce/notification/adapters/lambda/MarkNotificationReadHandler.java) |
| DELETE | `/v1/notifications` | Session | Body `NotificationRequestDto.DeleteDto`; app `NotificationApiConverter.toDeleteRequest(...)` | `StandardResponse<Void>` | Delete notification. [DeleteNotificationHandler](../notification/adapters/lambda/src/main/java/com/memecommerce/notification/adapters/lambda/DeleteNotificationHandler.java) |

## order

[CloudFormation routes](../infra/cfn/order/order.yml)

A `202 Accepted` response records intake. Poll the matching queue endpoint with its request ID before proceeding to payment. With time-sale routing active, the `v2/orders` mapping can point to the Dispatcher.

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/orders/from-cart` | Session | Header `Idempotency-Key` + body `OrderRequestDto.CreateFromCartDto`; app `OrderApiConverter.toCreateFromCartRequest(...)` | `StandardResponse<CreateOrderFromCartResponse>` | Create order from cart. [CreateOrderFromCartHandler](../order/adapters/lambda-create/src/main/java/com/memecommerce/order/adapters/lambda/create/CreateOrderFromCartHandler.java) |
| POST | `/v1/orders/prepare` | Session | Header `Idempotency-Key` + body `OrderRequestDto.PrepareDto`; app `OrderApiConverter.toPrepareRequest(...)` | `StandardResponse<PrepareOrderResponse>` | Prepare order. [PrepareRegistrationOrderHandler](../order/adapters/lambda-prepare/src/main/java/com/memecommerce/order/adapters/lambda/prepare/PrepareRegistrationOrderHandler.java) |
| POST | `/v1/orders/{id}/delivery-complete` | None | Path `id` + `Idempotency-Key` + body `OrderRequestDto.CompleteProductOrderWebhookDto` | `StandardResponse<CompleteProductOrderResult>` | Delivery completion webhook. [CompleteProductOrderHandler](../order/adapters/lambda-delivery-webhook/src/main/java/com/memecommerce/order/adapters/lambda/delivery/webhook/CompleteProductOrderHandler.java) |
| POST | `/v1/orders/{id}/fulfillment` | Session | Path `id` + `Idempotency-Key` | `StandardResponse<FulfillmentOrderResult>` | Request fulfillment. [RequestProductFulfillmentHandler](../order/adapters/lambda-fulfillment/src/main/java/com/memecommerce/order/adapters/lambda/fulfillment/RequestProductFulfillmentHandler.java) |
| POST | `/v1/orders/{id}/ship` | Session | Path `id` + `Idempotency-Key` | `StandardResponse<FulfillmentOrderResult>` | Record shipment. [ShipProductOrderHandler](../order/adapters/lambda-fulfillment/src/main/java/com/memecommerce/order/adapters/lambda/fulfillment/ShipProductOrderHandler.java) |
| POST | `/v2/orders/burst/prepare` | Session | `Idempotency-Key` + body with `targetType`, `targetId`, `quantity` and `unitPrice` plus product shipping fields when required | `202 Accepted` with a queue state envelope | Shared burst intake for `PRODUCT`, `EMOJI` and `MEME_EMOJI`. The deployed stack determines available queues. The previous `productId` and `emojiItemId` body fields are accepted. [BurstPrepareOrderLineHandler](../order/adapters/lambda-burst-prepare/src/main/java/com/memecommerce/order/adapters/lambda/burst/prepare/BurstPrepareOrderLineHandler.java) |
| POST | `/v2/orders/prepare` | Session | `Idempotency-Key` + body `OrderRequestDto.PrepareLineDto` | `StandardResponse<PrepareOrderLineResponse>` or `202 Accepted` with queue state | Poll the normal queue for an asynchronous receipt. [PrepareOrderLineHandler](../order/adapters/lambda-prepare/src/main/java/com/memecommerce/order/adapters/lambda/prepare/PrepareOrderLineHandler.java) |
| GET | `/v1/orders/health` | None | No request body | `StandardResponse<Map<String,Object>>` | Health check. [HealthCheckOrderHandler](../order/adapters/lambda/src/main/java/com/memecommerce/order/adapters/lambda/HealthCheckOrderHandler.java) |
| GET | `/v1/orders/me` | Session | Auth sub + query `cursor,size,status,type`; app `OrderApiConverter.toGetMyOrderPageRequest(...)` | `StandardResponse<PageResult<GetMyOrderResponse>>` | Query: `cursor`, `size`, `status`, `type`. [GetMyOrderSummaryPageHandler](../order/adapters/lambda-query/src/main/java/com/memecommerce/order/adapters/lambda/query/GetMyOrderSummaryPageHandler.java) |
| GET | `/v1/orders/summarized` | Session | Auth sub + query `cursor,size,status,type`; app `OrderApiConverter.toGetMyItemOrderPageRequest(...)` | `StandardResponse<PageResult<GetMyItemOrderResponse>>` | Query: `cursor`, `size`, `status`, `type`. [GetMyItemOrderSummaryPageHandler](../order/adapters/lambda-query/src/main/java/com/memecommerce/order/adapters/lambda/query/GetMyItemOrderSummaryPageHandler.java) |
| GET | `/v1/orders/{id}` | Session | Path `id` + auth sub; app `OrderApiConverter.toGetRequest(...)` | `StandardResponse<GetOrderResponse>` | Get order. [GetOrderHandler](../order/adapters/lambda-query/src/main/java/com/memecommerce/order/adapters/lambda/query/GetOrderHandler.java) |
| GET | `/v2/orders/burst/prepare/queue/{id}` | Session | Path `id` is the request ID | `StandardResponse` queue state | Poll on the route that accepted the order. Requires `DeployBurstOrderHandlers`. [GetQueuedBurstOrderHandler](../order/adapters/lambda-burst-prepare/src/main/java/com/memecommerce/order/adapters/lambda/burst/prepare/GetQueuedBurstOrderHandler.java) |
| GET | `/v2/orders/prepare/queue/{id}` | Session | Path `id` is the request ID | `StandardResponse` queue state | Poll on the route that accepted the order. [GetQueuedProductOrderHandler](../order/adapters/lambda-prepare/src/main/java/com/memecommerce/order/adapters/lambda/prepare/GetQueuedProductOrderHandler.java) |
| PATCH | `/v1/orders/{id}/cancel` | Session | Path `orderId` + body `OrderRequestDto.CancelOneDto`; app `OrderApiConverter.toCancelRequest(...)` | `StandardResponse<CancelOrderResponse>` | Cancel order. [CancelOrderHandler](../order/adapters/lambda-cancel/src/main/java/com/memecommerce/order/adapters/lambda/cancel/CancelOrderHandler.java) |
| PATCH | `/v1/orders/{id}/receipt` | Session | Path `id` + `Idempotency-Key` | `StandardResponse<ConfirmProductOrderReceiptResult>` | Buyer receipt confirmation. [ConfirmProductOrderReceiptHandler](../order/adapters/lambda-delivery/src/main/java/com/memecommerce/order/adapters/lambda/delivery/ConfirmProductOrderReceiptHandler.java) |
| PATCH | `/v1/orders/{id}/refund` | Session | Path `orderId` + body `OrderRequestDto.RefundDto`; app `OrderApiConverter.toRefundOrderCommand(...)` | `StandardResponse<RefundOrderResponse>` | Refund order. [RefundOrderHandler](../order/adapters/lambda-refund/src/main/java/com/memecommerce/order/adapters/lambda/refund/RefundOrderHandler.java) |
| PATCH | `/v1/orders/{id}/restore` | Session | Path `id` + auth sub; app `OrderApiConverter.toDeleteRestoreRequest(..., false)` | `204 No Content` | Restore order. [RestoreOrderHandler](../order/adapters/lambda/src/main/java/com/memecommerce/order/adapters/lambda/RestoreOrderHandler.java) |
| PATCH | `/v1/orders/{id}/soft-delete` | Session | Path `id` + auth sub; app `OrderApiConverter.toDeleteRestoreRequest(..., true)` | `204 No Content` | Soft delete order. [SoftDeleteOrderHandler](../order/adapters/lambda/src/main/java/com/memecommerce/order/adapters/lambda/SoftDeleteOrderHandler.java) |

## payment

[CloudFormation routes](../infra/cfn/payment/payment.yml) | [Burst CloudFormation routes](../infra/cfn/payment/burst-payment.yml)

With time-sale routing active, the Dispatcher sends pinned emoji-item orders to general confirmation and pinned product orders to burst confirmation.

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v2/payments/confirm` | Session | `Idempotency-Key` + body `PaymentRequestDto.ConfirmOrderDto` | `StandardResponse<PaymentResponseDto.ConfirmOrderDto>` | Confirm Toss payment against the stored order. [ConfirmPaymentHandlerV2](../payment/adapters/lambda/src/main/java/com/memecommerce/payment/adapters/lambda/ConfirmPaymentHandlerV2.java) |
| POST | `/v2/payments/burst/confirm` | Session | `Idempotency-Key` + body `PaymentRequestDto.ConfirmOrderDto` | `StandardResponse<PaymentResponseDto.ConfirmOrderDto>` | Confirm payment for a burst order. Available with the Burst Payment template. [BurstConfirmPaymentHandlerV2](../payment/adapters/lambda-burst-confirm/src/main/java/com/memecommerce/payment/adapters/lambda/burst/confirm/BurstConfirmPaymentHandlerV2.java) |

## post

[CloudFormation routes](../infra/cfn/post/post.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/posts` | Session | Body `PostRequestDto.CreateOneDto`; app `PostApiConverter.toCreateRequest(...)` | `StandardResponse<CreatePostResponse>` | Create post. [CreatePostHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/CreatePostHandler.java) |
| GET | `/v1/posts/public` | None | No body; public summary list request built in handler/app | `StandardResponse<List<GetPublicPostSummaryResponse>>` | Public post summary. [GetPublicPostSummaryListHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/GetPublicPostSummaryListHandler.java) |
| GET | `/v1/posts/summarized` | Session | Query `cursor,size,sort,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetPostSummaryPageResponse>>` | Query: `cursor`, `size`, `sort`, `status`, `mine`. Response item exposes `commentCount` and `reactionCount` only; no embedded `reactionSummaries`. [GetPostSummaryPageHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/GetPostSummaryPageHandler.java) |
| GET | `/v1/posts/{id}` | Session | Path `id`; app `PostApiConverter.toGetPostRequest(...)` | `StandardResponse<GetPostResponse>` | Post details include comment and reaction counts. Use the comment and reaction APIs for items. [GetPostHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/GetPostHandler.java) |
| PATCH | `/v1/posts/{id}` | Session | Path `id` + body `PostRequestDto.PatchOneDto`; app `PostApiConverter.toPatchRequest(...)` | `StandardResponse<PatchPostResponse>` | Post details include comment and reaction counts. Use the comment and reaction APIs for items. [PatchPostHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/PatchPostHandler.java) |
| PATCH | `/v1/posts/{id}/images` | Session | Path `id` + body `PostRequestDto.PatchImageDto`; app `PostApiConverter.toPatchImageRequest(...)` | `StandardResponse<PatchPostImageResponse>` | Patch post images. [PatchPostImageHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/PatchPostImageHandler.java) |
| PATCH | `/v1/posts/{id}/restore` | Session | Path `id` + auth sub; app `PostApiConverter.toSoftDeleteOrRestorePostRequest(..., false)` | `204 No Content` | Restore post. [RestorePostHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/RestorePostHandler.java) |
| PATCH | `/v1/posts/{id}/soft-delete` | Session | Path `id` + auth sub; app `PostApiConverter.toSoftDeleteOrRestorePostRequest(..., true)` | `204 No Content` | Soft delete post. [SoftDeletePostHandler](../post/adapters/lambda/src/main/java/com/memecommerce/post/adapters/lambda/SoftDeletePostHandler.java) |

## product

[CloudFormation routes](../infra/cfn/product/product.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/products/drafts` | Session | Body `ProductRequestDto.CreateDraftDto`; app `ProductApiConverter.toCreateRequest(...)` | `StandardResponse<CreateProductDraftResponse>` | Create product draft. [CreateProductDraftHandler](../product/adapters/lambda-crud/src/main/java/com/memecommerce/product/adapter/lambda/crud/CreateProductDraftHandler.java) |
| GET | `/v1/products/health` | None | No request body | `StandardResponse<Map<String,Object>>` | Health check. [HealthCheckProductHandler](../product/adapters/lambda/src/main/java/com/memecommerce/product/adapters/lambda/HealthCheckProductHandler.java) |
| GET | `/v1/products/name/duplicate` | Session | Query `productName`; service availability check | `StandardResponse<String>` | Query: `productName`. [CheckProductNameAvailabilityHandler](../product/adapters/lambda-query/src/main/java/com/memecommerce/product/adapters/lambda/query/CheckProductNameAvailabilityHandler.java) |
| GET | `/v1/products/summarized` | Session | Query `cursor,size,status,mine`; handler builds summary-page port request | `StandardResponse<PageResult<GetProductSummaryResponse>>` | Query: `cursor`, `size`, `status`, `mine`. [GetProductSummaryPageHandler](../product/adapters/lambda-query/src/main/java/com/memecommerce/product/adapters/lambda/query/GetProductSummaryPageHandler.java) |
| GET | `/v1/products/{id}` | None | Path `id` + optional auth; app `ProductApiConverter.toGetDetailsRequest(...)` | `StandardResponse<GetProductResponse>` | Get product details. [GetProductDetailsHandler](../product/adapters/lambda-query/src/main/java/com/memecommerce/product/adapters/lambda/query/GetProductDetailsHandler.java) |
| PATCH | `/v1/products/{id}` | Session | Path `id` + body `ProductRequestDto.PatchOneDto`; app `ProductApiConverter.toPatchRequest(...)` | `StandardResponse<PatchProductResponse>` | Patch product. [PatchProductHandler](../product/adapters/lambda-crud/src/main/java/com/memecommerce/product/adapter/lambda/crud/PatchProductHandler.java) |
| PATCH | `/v1/products/{id}/approve` | Session | Path `id` + auth sub; app `ProductApiConverter.toApproveRejectRequest(..., approve)` | `StandardResponse<ApproveRejectProductResponse>` | Approve product. [ApproveProductHandler](../product/adapters/lambda/src/main/java/com/memecommerce/product/adapters/lambda/ApproveProductHandler.java) |
| PATCH | `/v1/products/{id}/reject` | Session | Path `id` + auth sub; app `ProductApiConverter.toApproveRejectRequest(..., reject)` | `StandardResponse<ApproveRejectProductResponse>` | Reject product. [RejectProductHandler](../product/adapters/lambda/src/main/java/com/memecommerce/product/adapters/lambda/RejectProductHandler.java) |
| PATCH | `/v1/products/{id}/restore` | Session | Path `id` + auth sub; app `ProductApiConverter.toDeleteRequest(..., false)` | `204 No Content` | Restore product. [RestoreProductHandler](../product/adapters/lambda/src/main/java/com/memecommerce/product/adapters/lambda/RestoreProductHandler.java) |
| PATCH | `/v1/products/{id}/soft-delete` | Session | Path `id` + auth sub; app `ProductApiConverter.toDeleteRequest(..., true)` | `204 No Content` | Soft delete product. [SoftDeleteProductHandler](../product/adapters/lambda/src/main/java/com/memecommerce/product/adapters/lambda/SoftDeleteProductHandler.java) |
| PATCH | `/v1/products/{id}/tags` | Session | Path `id` + body `ProductRequestDto.PatchTagsDto`; app `ProductApiConverter.toPatchTagsRequest(...)` | `StandardResponse<PatchProductTagsResponse>` | Patch product tags. [PatchProductTagsHandler](../product/adapters/lambda-crud/src/main/java/com/memecommerce/product/adapter/lambda/crud/PatchProductTagsHandler.java) |

## promotion

[CloudFormation routes](../infra/cfn/promotion/promotion.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/promotions` | Session | Body `PromotionRequestDto.RegisterDto`; app `PromotionApiConverter.toRegisterRequest(...)` | `StandardResponse<RegisterPromotionResponse>` | Register promotion. [RegisterPromotionHandler](../promotion/adapters/lambda-register/src/main/java/com/memecommerce/promotion/adapters/lambda/register/RegisterPromotionHandler.java) |
| GET | `/v1/promotions` | None | Query `size,cursor`; app `PromotionApiConverter.toGetPromotionSummaryPageRequest(...)` | `StandardResponse<PageResult<GetPromotionSummaryResponse>>` | Query: `size`, `cursor`. [GetPromotionSummaryPageHandler](../promotion/adapters/lambda-query/src/main/java/com/memecommerce/promotion/adapters/lambda/query/GetPromotionSummaryPageHandler.java) |
| GET | `/v1/promotions/calendar` | Session | Query `type,month,timeZone` | `StandardResponse` monthly schedule | Promotion calendar. [GetPromotionMonthlyScheduleHandler](../promotion/adapters/lambda-query/src/main/java/com/memecommerce/promotion/adapters/lambda/query/GetPromotionMonthlyScheduleHandler.java) |
| GET | `/v1/promotions/my` | Session | Query `size,status,cursor` | `StandardResponse<PageResult<GetMyPromotionResponse>>` | Promotions belonging to the caller. [GetMyPromotionPageHandler](../promotion/adapters/lambda-query/src/main/java/com/memecommerce/promotion/adapters/lambda/query/GetMyPromotionPageHandler.java) |
| GET | `/v1/promotions/period` | Session | Query `type,startAt,endAt`; app `PromotionApiConverter.toGetPromotionRegistrationPeriodRequest(...)` | `StandardResponse<GetPromotionRegistrationPeriodResponse>` | Query: `type`, `startAt`, `endAt`. [CheckPromotionRegistrationPeriodHandler](../promotion/adapters/lambda-query/src/main/java/com/memecommerce/promotion/adapters/lambda/query/CheckPromotionRegistrationPeriodHandler.java) |
| GET | `/v1/promotions/{id}` | None | Path `id`; get promotion request built in handler/app | `StandardResponse<GetPromotionResponse>` | Get promotion. [GetPromotionHandler](../promotion/adapters/lambda-query/src/main/java/com/memecommerce/promotion/adapters/lambda/query/GetPromotionHandler.java) |
| GET | `/v1/promotions/{id}/performance` | Session | Auth sub + path `id`; app `PromotionApiConverter.toGetPerformanceRequest(...)` | `StandardResponse<GetPromotionPerformanceResponse>` | Get promotion performance. [GetPromotionPerformanceHandler](../promotion/adapters/lambda-performance/src/main/java/com/memecommerce/promotion/adapters/lambda/performance/GetPromotionPerformanceHandler.java) |
| PATCH | `/v1/promotions/{id}` | Session | Path `id` + body `PromotionRequestDto.PatchDto`; app `PromotionApiConverter.toPatchRequest(...)` | `StandardResponse<PatchPromotionResponse>` | Patch promotion. [PatchPromotionHandler](../promotion/adapters/lambda/src/main/java/com/memecommerce/promotion/adapters/lambda/PatchPromotionHandler.java) |
| PATCH | `/v1/promotions/{id}/approve` | Session | Path `id` + required query `flags`. For `false` supply `PromotionRequestDto.RejectDto`. | `StandardResponse<PatchPromotionResponse>` | Administrator draft approval or rejection. [ApprovePromotionDraftHandler](../promotion/adapters/lambda/src/main/java/com/memecommerce/promotion/adapters/lambda/ApprovePromotionDraftHandler.java) |
| PATCH | `/v1/promotions/{id}/approve-final` | Session | Path `id` + required query `flags` and conditional `ApproveFinalDto` | `StandardResponse<ApprovePromotionFinalResponse>` | Administrator final review. [ApprovePromotionFinalHandler](../promotion/adapters/lambda/src/main/java/com/memecommerce/promotion/adapters/lambda/ApprovePromotionFinalHandler.java) |
| PATCH | `/v1/promotions/{id}/approve-requester-final` | Session | Path `id` + required query `flags` and conditional `ApproveFinalDto` | `StandardResponse<ApproveRequesterPromotionFinalResponse>` | Requester final review. [ApproveRequestPromotionFinalHandler](../promotion/adapters/lambda/src/main/java/com/memecommerce/promotion/adapters/lambda/ApproveRequestPromotionFinalHandler.java) |
| PATCH | `/v1/promotions/{id}/restore` | Session | Path `id` + auth sub; app `PromotionApiConverter.toSoftDeleteOrRestoreRequest(..., false)` | `StandardResponse<Void>` | Restore promotion. [RestorePromotionHandler](../promotion/adapters/lambda/src/main/java/com/memecommerce/promotion/adapters/lambda/RestorePromotionHandler.java) |
| PATCH | `/v1/promotions/{id}/soft-delete` | Session | Path `id` + auth sub; app `PromotionApiConverter.toSoftDeleteOrRestoreRequest(..., true)` | `StandardResponse<Void>` | Soft delete promotion. [SoftDeletePromotionHandler](../promotion/adapters/lambda/src/main/java/com/memecommerce/promotion/adapters/lambda/SoftDeletePromotionHandler.java) |

## reaction

[CloudFormation routes](../infra/cfn/reaction/reaction.yml)

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/reactions` | Session | Body `ReactionRequestDto.CreateOneDto`; app `ReactionApiConverter.toCreateRequest(...)` | `StandardResponse<CreateReactionResponse>` | Create reaction. [CreateReactionHandler](../reaction/adapters/lambda/src/main/java/com/memecommerce/reaction/adapters/lambda/CreateReactionHandler.java) |
| GET | `/v1/reactions/summary` | None | Query `targetType,targetId,emojiType,sort,cursor,size`; app `ReactionApiConverter.toGetSummaryPageRequest(...)` | `StandardResponse<PageResult<GetReactionSummaryPageResponse>>` | Query: `targetType`, `targetId`, `emojiType`, `sort`. Dedicated reaction view API for post/comment targets; use `targetType=POST` or `targetType=COMMENT` with `targetId`. [GetReactionSummaryPageHandler](../reaction/adapters/lambda/src/main/java/com/memecommerce/reaction/adapters/lambda/GetReactionSummaryPageHandler.java) |
| DELETE | `/v1/reactions/{id}` | Session | Path `id` + auth sub; app `ReactionApiConverter.toCancelRequest(...)` | `204 No Content` | Cancel reaction. [CancelReactionHandler](../reaction/adapters/lambda/src/main/java/com/memecommerce/reaction/adapters/lambda/CancelReactionHandler.java) |

## user

[CloudFormation routes](../infra/cfn/user/user.yml)

The `v1/auth` and `v1/users` mappings point to the same User HTTP API. The login, callback, refresh and logout functions are reachable through either mapping when both mappings are enabled. Use the account endpoints under `/v1/users`.

| Method | Path | Gateway | Request | Success response | Notes and handler |
| --- | --- | --- | --- | --- | --- |
| POST | `/v1/auth/logout` | None | Cookie `__Host-sessionId` or legacy `sessionId` | `204 No Content` with session cookie deletion | Logout. [LogoutHandlerV2](../user/adapters/lambda-auth-logout/src/main/java/com/memecommerce/user/adapters/lambda/auth/logout/LogoutHandlerV2.java) |
| POST | `/v1/auth/refresh` | None | Cookie `__Host-sessionId` or legacy `sessionId` | `StandardResponse<RefreshResponse>` with refreshed session cookie | Refresh session. [RefreshHandlerV2](../user/adapters/lambda-auth-refresh/src/main/java/com/memecommerce/user/adapters/lambda/auth/refresh/RefreshHandlerV2.java) |
| POST | `/v1/users/logout` | None | Cookie `__Host-sessionId` or legacy `sessionId` | `204 No Content` with session cookie deletion | Logout. [LogoutHandlerV2](../user/adapters/lambda-auth-logout/src/main/java/com/memecommerce/user/adapters/lambda/auth/logout/LogoutHandlerV2.java) |
| POST | `/v1/users/me/email/resend` | Session | Cookie `__Host-sessionId` | `StandardResponse` verification result | Resend verification code. [ResendUserEmailVerificationHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/ResendUserEmailVerificationHandler.java) |
| POST | `/v1/users/me/email/verify` | Session | Cookie `__Host-sessionId` + body `UserEmailRequestDto` with code | `StandardResponse` verification result | Verify the new email. [VerifyUserEmailHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/VerifyUserEmailHandler.java) |
| POST | `/v1/users/refresh` | None | Cookie `__Host-sessionId` or legacy `sessionId` | `StandardResponse<RefreshResponse>` with refreshed session cookie | Refresh session. [RefreshHandlerV2](../user/adapters/lambda-auth-refresh/src/main/java/com/memecommerce/user/adapters/lambda/auth/refresh/RefreshHandlerV2.java) |
| GET | `/v1/auth/callback` | None | Query callback params; app `UserApiConverter.toAuthCallbackRequest(...)` | `302 Redirect` with session cookie | Cognito auth callback. [AuthCallbackHandlerV2](../user/adapters/lambda-auth-callback/src/main/java/com/memecommerce/user/adapters/lambda/auth/callback/AuthCallbackHandlerV2.java) |
| GET | `/v1/auth/login` | None | Query `provider`; builds Cognito Hosted UI authorize URL | `302 Redirect` | Hosted UI login redirect. [LoginHandlerV2](../user/adapters/lambda-auth/src/main/java/com/memecommerce/user/adapters/lambda/auth/login/LoginHandlerV2.java) |
| GET | `/v1/users/callback` | None | Query callback params; app `UserApiConverter.toAuthCallbackRequest(...)` | `302 Redirect` with session cookie | Cognito auth callback. [AuthCallbackHandlerV2](../user/adapters/lambda-auth-callback/src/main/java/com/memecommerce/user/adapters/lambda/auth/callback/AuthCallbackHandlerV2.java) |
| GET | `/v1/users/health` | None | No request body | `StandardResponse<Map<String,Object>>` | Health check. [HealthCheckUserHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/HealthCheckUserHandler.java) |
| GET | `/v1/users/login` | None | Query `provider`; builds Cognito Hosted UI authorize URL | `302 Redirect` | Hosted UI login redirect. [LoginHandlerV2](../user/adapters/lambda-auth/src/main/java/com/memecommerce/user/adapters/lambda/auth/login/LoginHandlerV2.java) |
| GET | `/v1/users/me` | Session | Auth sub; service get-my-info request | `StandardResponse<GetUserResponse>` | Get my info. [GetMyInfoHandler](../user/adapters/get-my-info-lambda/src/main/java/com/memecommerce/user/adapters/lambda/GetMyInfoHandler.java) |
| PATCH | `/v1/users/me` | Session | Auth sub + body `UserRequestDto.PatchOneDto`; app `UserApiConverter.toPatchRequest(...)` | `StandardResponse<PatchUserResponse>` | Patch my info. [PatchMyInfoHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/PatchMyInfoHandler.java) |
| PATCH | `/v1/users/me/email` | Session | Cookie `__Host-sessionId` + body `UserEmailRequestDto` with email | `StandardResponse` verification result | Request an email change. [ChangeUserEmailHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/ChangeUserEmailHandler.java) |
| PATCH | `/v1/users/nickname` | Session | Query `nickname` | `StandardResponse<CheckNicknameResponse>` | Check nickname availability. [CheckNicknameHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/CheckNicknameHandler.java) |
| PATCH | `/v1/users/restore` | Session | Auth sub; app `UserApiConverter.toSoftDeleteOrRestoreRequest(..., false)` | `204 No Content` | Restore user. [RestoreUserHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/RestoreUserHandler.java) |
| PATCH | `/v1/users/role` | Session | Auth sub + body `UserRequestDto.PatchRoleDto`; app `UserApiConverter.toPatchRoleCommand(...)` | `StandardResponse<PatchRoleResponse>` | Patch role. [PatchRoleHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/PatchRoleHandler.java) |
| PATCH | `/v1/users/softDelete` | Session | Auth sub; app `UserApiConverter.toSoftDeleteOrRestoreRequest(..., true)` | `204 No Content` | Soft delete user. [SoftDeleteUserHandler](../user/adapters/lambda/src/main/java/com/memecommerce/user/adapters/lambda/SoftDeleteUserHandler.java) |

## Burst stacks and separate test APIs

Burst and Cost Optimizer templates also define shared application routes. The entries below cover their additional paths and the separately deployed Best Practice and Blue–Green test entry points.

| Method | Path | Gateway | Request and success response | Scope |
| --- | --- | --- | --- | --- |
| GET | `/v1/products/burst/{id}` | None | Product ID. `StandardResponse<GetProductResponse>`. | [Burst Product API](../infra/cfn/product/burst-product.yml). |
| GET | `/v1/commerce-catalogs/burst/my/{id}` | Session | Catalog ID. `StandardResponse<GetCommerceCatalogItemResponse>` or `204 No Content`. | [Burst CommerceCatalog API](../infra/cfn/commercecatalog/burst-commerce.catalog.yml). |
| POST | `/v2/orders/burst/prepare` | Session | `Idempotency-Key` and `OrderRequestDto.BurstPrepareProductDto`. `202 Accepted` with queue state. | [Burst Order stack](../infra/cfn/order/burst-order.yml). |
| GET | `/v2/orders/burst/prepare/queue/{id}` | Session | Request ID. `StandardResponse` with queue state. | [Burst Order stack](../infra/cfn/order/burst-order.yml). |
| POST | `/v2/payments/burst/confirm` | Session | `Idempotency-Key` and `PaymentRequestDto.ConfirmOrderDto`. `StandardResponse<PaymentResponseDto.ConfirmOrderDto>`. | [Burst Payment stack](../infra/cfn/payment/burst-payment.yml). |
| POST | `/burst/prepare` | Session | `Idempotency-Key` and `OrderRequestDto.BurstPrepareEmojiItemDto`. `202 Accepted` with queue state. | Relative to the [Cost Optimizer](../infra/cfn/order/cost-optimized-emoji-item-order.yml), [Best Practice](../infra/cfn/order/best-practice-emoji-item-order.yml), or [Blue–Green Router](../infra/cfn/order/emoji-item-order-blue-green.yml) base URL. |
| GET | `/burst/prepare/queue/{id}` | Session | Request ID. `StandardResponse` with queue state. | Relative to the same test API used for intake. The Blue–Green router forwards existing IDs to their original backend. |
| GET | `/health` | None | Dispatcher health response. | Relative to either [time-sale Dispatcher API](../infra/cfn/promotion/time-sale-routing.yml). |

The [time-sale Dispatcher](../infra/runtime/time-sale/runtime.py) forwards the mapped v2 order and payment paths. The [Blue–Green test router](../infra/runtime/emoji-order-blue-green/router.py) has its own base URL and only handles the two emoji-item queue routes shown above.

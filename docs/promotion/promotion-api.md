# Promotion API Specification

Base URL:

- dev: `https://api.dev.baegobiseu.com`
- prod: `https://api.baegobiseu.com`

Common headers:

| Name | Required | Description |
| --- | --- | --- |
| `Content-Type: application/json` | required when a request body exists | JSON request body |
| `Authorization` or session auth context | required for authenticated endpoints | Lambda handlers use authorizer claim `sub` as the user identifier |

Common success wrapper:

```json
{
  "statusCode": 200,
  "ok": true,
  "data": {}
}
```

Common error body:

```json
{
  "ok": false,
  "error": "ERROR_CODE",
  "message": "error message"
}
```

Date/time format:

- request: ISO-8601 instant string, example `2026-05-14T00:00:00Z`
- response: `DateTimeFormatter.ISO_INSTANT`

Numeric response format:

- `promotionFee` is returned as string.

Enums:

| Field | Values |
| --- | --- |
| `status` | `PAYMENT_PENDING`, `REQUESTED`, `ACTIVE`, `ENDED`, `REJECTED`, `DELETED` |
| `cancelReason` | `USER_REQUESTED`, `PAYMENT_FAILED_REQUIRED`, `PRODUCT_UNAVAILABLE`, `PAYMENT_FAILED`, `POLICY_VIOLATION`, `ADMIN_REJECTED`, `ETC` |

## POST `/v1/promotions`

Registers a promotion.

Request body:

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `productId` | string | yes | max 64 |
| `type` | string | yes | max 32 |
| `title` | string | no | max 80 |
| `description` | string | no | max 1000 |
| `promotionFee` | decimal | yes | `>= 0` |
| `startAt` | string | yes | ISO instant, future or present |
| `endAt` | string | yes | ISO instant, future, must be after `startAt` |

Example:

```json
{
  "productId": "product-001",
  "type": "MAIN_BANNER",
  "title": "Spring promotion",
  "description": "Main banner promotion",
  "promotionFee": 10000,
  "startAt": "2026-05-14T00:00:00Z",
  "endAt": "2026-05-21T00:00:00Z"
}
```

Response `200` data:

```json
{
  "id": "promotion-id",
  "productId": "product-001",
  "userSub": "user-sub",
  "type": "MAIN_BANNER",
  "status": "PAYMENT_PENDING",
  "title": "Spring promotion",
  "description": "Main banner promotion",
  "promotionFee": "10000",
  "startAt": "2026-05-14T00:00:00Z",
  "endAt": "2026-05-21T00:00:00Z",
  "createdAt": "2026-05-14T00:00:00Z",
  "updatedAt": "2026-05-14T00:00:00Z"
}
```

## GET `/v1/promotions`

Gets displayable promotion list.

Query parameters:

| Name | Type | Required | Default | Rule |
| --- | --- | --- | --- | --- |
| `size` | integer | no | `10` | max effective size is `10` |
| `productId` | string | no | - | exact filter |
| `type` | string | no | - | exact filter |
| `status` | string | no | `ACTIVE` | `PromotionStatus` |
| `displayAt` | string | no | server `Instant.now()` | ISO instant |

Example:

```text
GET /v1/promotions?size=10&status=ACTIVE&displayAt=2026-05-14T00:00:00Z
```

Response `200` data:

```json
{
  "size": 1,
  "promotions": [
    {
      "id": "promotion-id",
      "productId": "product-001",
      "userSub": "user-sub",
      "type": "MAIN_BANNER",
      "status": "ACTIVE",
      "previousStatus": "REQUESTED",
      "cancelReason": null,
      "title": "Spring promotion",
      "description": "Main banner promotion",
      "promotionFee": "10000",
      "startAt": "2026-05-14T00:00:00Z",
      "endAt": "2026-05-21T00:00:00Z",
      "createdAt": "2026-05-14T00:00:00Z",
      "updatedAt": "2026-05-14T00:00:00Z"
    }
  ]
}
```

## GET `/v1/promotions/{id}`

Gets a promotion by id.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Response `200` data:

```json
{
  "id": "promotion-id",
  "productId": "product-001",
  "userSub": "user-sub",
  "type": "MAIN_BANNER",
  "status": "ACTIVE",
  "previousStatus": "REQUESTED",
  "cancelReason": null,
  "title": "Spring promotion",
  "description": "Main banner promotion",
  "promotionFee": "10000",
  "startAt": "2026-05-14T00:00:00Z",
  "endAt": "2026-05-21T00:00:00Z",
  "createdAt": "2026-05-14T00:00:00Z",
  "updatedAt": "2026-05-14T00:00:00Z",
  "deletedAt": null
}
```

## PATCH `/v1/promotions/{id}`

Patches promotion fields.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Request body:

At least one field is required.

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `status` | string | no | `PromotionStatus`, max 32 |
| `cancelReason` | string | no | `PromotionCancelReason`, max 32 |
| `title` | string | no | max 80 |
| `description` | string | no | max 1000 |
| `promotionFee` | decimal | no | `>= 0` |
| `startAt` | string | no | ISO instant, future or present |
| `endAt` | string | no | ISO instant, future |

If both `startAt` and `endAt` are provided, `startAt` must be before `endAt`.

Example:

```json
{
  "title": "Updated title",
  "description": "Updated description",
  "promotionFee": 12000
}
```

Response `200` data: same shape as `GetPromotionResponse`.

## PATCH `/v1/promotions/{id}/apply`

Applies a promotion.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Request body: none.

Response `200` data: same shape as `PatchPromotionResponse`.

## PATCH `/v1/promotions/{id}/reject`

Rejects a promotion.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Request body:

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `cancelReason` | string | yes | `PromotionCancelReason` |

Example:

```json
{
  "cancelReason": "ADMIN_REJECTED"
}
```

Response `200` data: same shape as `PatchPromotionResponse`.

## PATCH `/v1/promotions/{id}/payment/confirm`

Confirms Toss payment for a promotion.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Request body:

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `paymentKey` | string | yes | max 128 |
| `amount` | long | yes | payment amount |
| `idempotencyKey` | string | yes | length 8-128 |
| `currency` | string | no | max 3, example `KRW` |

Example:

```json
{
  "paymentKey": "toss-payment-key",
  "amount": 10000,
  "idempotencyKey": "PROMOTION#promotion-id",
  "currency": "KRW"
}
```

Response `200` data: same shape as `PatchPromotionResponse`.

## PATCH `/v1/promotions/{id}/restore`

Restores a soft-deleted promotion.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Request body: none.

Response `200` body:

```json
null
```

Implementation note:

- CloudFormation route is `/v1/promotions/{id}/restore`.
- Current `RestorePromotionHandler` reads `id` from query parameter instead of path parameter. Client-facing API should use the path id, but the handler should be aligned before relying on this endpoint in production.

## PATCH `/v1/promotions/{id}/soft-delete`

Soft-deletes a promotion.

Path parameters:

| Name | Type | Required |
| --- | --- | --- |
| `id` | string | yes |

Request body: none.

Response `200` body:

```json
null
```

Implementation note:

- CloudFormation route is `/v1/promotions/{id}/soft-delete`.
- Current `SoftDeletePromotionHandler` reads `id` from query parameter instead of path parameter. Client-facing API should use the path id, but the handler should be aligned before relying on this endpoint in production.

## Scheduled Cleanup

Lambda handler:

```text
com.memecommerce.promotion.adapters.lambda.CleanupPromotionHandler::handleRequest
```

Schedule:

```text
rate(7 days)
```

This is not a public HTTP API. It calls `PromotionRetentionApplicationServiceV1#cleanupExpired()` and logs:

- `softDeletedCount`
- `hardDeletedCount`
- `totalDeletedCount`

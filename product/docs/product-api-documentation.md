# Product API Documentation

> 湲곗? ?뚯씪: Product Lambda Handler, ProductRequestDto, ProductApiConverter, ProductApiParser  
> 臾몄꽌 ?뚯씪紐? `product-api-documentation.md`

---

## 1. 怨듯넻 ?ы빆

### 1.1 Base Path

```http
/v1/products
```

### 1.2 ?몄쬆 諛⑹떇

?遺遺꾩쓽 Product API??JWT 湲곕컲 ?몄쬆 ?뺣낫瑜??ъ슜?쒕떎.

```http
Authorization: Bearer {accessToken}
```

Handler 湲곗??쇰줈 `AuthClaims.extractSub(...)`瑜??듯빐 ?ъ슜???앸퀎??`sub`瑜?異붿텧?쒕떎.

?? ?꾩옱 Handler 湲곗??쇰줈 ?꾨옒 API???몄쬆 寃利앹씠 ?녿떎.

| API | ?몄쬆 |
|---|---|
| `GET /v1/products/search` | Handler 湲곗? ?몄쬆 ?놁쓬 |
| `GET /v1/products/health` | Handler 湲곗? ?몄쬆 ?놁쓬 |

### 1.3 硫깅벑????

?꾩옱 Product API 臾몄꽌 湲곗??쇰줈 硫깅벑???ㅻ? Header ?먮뒗 Body?먯꽌 諛쏅뒗 API???녿떎.

### 1.4 怨듯넻 ?깃났 ?묐떟 ?뺤떇

?遺遺꾩쓽 ?깃났 ?묐떟? `StandardResponse.ok(...)` ?뺥깭濡?媛먯떥??諛섑솚?쒕떎.

```json
{
  "ok": true,
  "data": {}
}
```

?? `soft-delete`, `restore` 怨꾩뿴? `204 No Content` ?묐떟??諛섑솚?쒕떎.

### 1.5 怨듯넻 ?먮윭 ?묐떟

| ?곹솴 | ?묐떟 |
|---|---|
| ?몄쬆 ?뺣낫 ?놁쓬 | `403 Forbidden` |
| ?붿껌 媛?寃利??ㅽ뙣 | `400 Bad Request` |
| Bean Validation ?ㅽ뙣 | `400 Bad Request` / `VALIDATION_ERROR` |
| 由ъ냼???놁쓬 | `404 Not Found` |
| ?꾨찓??鍮꾩쫰?덉뒪 ?덉쇅 | `DomainErrorHttpMapper` 湲곗? ?곹깭 肄붾뱶 |
| 議곌굔遺 ?낅뜲?댄듃 異⑸룎 | `409 Conflict` |
| ?????녿뒗 ?쒕쾭 ?ㅻ쪟 | `500 Internal Server Error` |

---

## 2. ?곹뭹 珥덉븞 ?앹꽦 API

### 2.1 湲곕낯 ?뺣낫

```http
POST /v1/products/drafts
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `create-product-draft-adapters` |
| Handler | `CreateProductDraftHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | JSON |
| ?묐떟 Body | `StandardResponse<CreateProductDraftResponse>` |

### 2.2 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 2.3 ?붿껌 Body

```json
{
  "name": "?곹뭹紐?,
  "description": "?곹뭹 ?ㅻ챸",
  "quantity": 10,
  "price": "12000",
  "categories": "EMOJI",
  "coverImageKey": "products/cover.png",
  "imageKeyList": [
    "products/image-1.png",
    "products/image-2.png"
  ],
  "certificateKeyList": [
    "products/cert-1.png"
  ],
  "images": [
    {
      "key": "products/image-1.png",
      "filename": "image-1.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "certificates": [
    {
      "key": "products/cert-1.png",
      "filename": "cert-1.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "isCertificateVisible": true,
  "productTags": [
    "CUTE",
    "FUNNY"
  ],
  "searchable": true,
  "searchBoostScore": 10
}
```

### 2.4 ?붿껌 ?꾨뱶

| ?꾨뱶 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `name` | String | 沅뚯옣 | ?곹뭹紐?|
| `description` | String | ?좏깮 | ?곹뭹 ?ㅻ챸 |
| `quantity` | Long | 沅뚯옣 | ?곹뭹 ?섎웾 |
| `price` | String | ?꾩닔 | ?곹뭹 媛寃? API?먯꽌??String?쇰줈 諛쏄퀬 App 怨꾩링?쇰줈 ?섍만 ??BigDecimal濡?蹂??|
| `categories` | String | ?좏깮 | ?곹뭹 移댄뀒怨좊━ |
| `coverImageKey` | String | 沅뚯옣 | ????대?吏 S3 Key |
| `imageKeyList` | List<String> | ?좏깮 | ?대?吏 S3 Key 紐⑸줉 |
| `certificateKeyList` | List<String> | ?좏깮 | ?몄쬆??S3 Key 紐⑸줉 |
| `images` | List<S3ObjectMeta> | ?좏깮 | ?대?吏 硫뷀??곗씠??紐⑸줉 |
| `certificates` | List<S3ObjectMeta> | ?좏깮 | ?몄쬆??硫뷀??곗씠??紐⑸줉 |
| `isCertificateVisible` | boolean | ?좏깮 | ?몄쬆???몄텧 ?щ? |
| `productTags` | List<String> | 沅뚯옣 | ?곹뭹 ?쒓렇 紐⑸줉 |
| `searchable` | boolean | ?좏깮 | 寃???몄텧 ?щ? |
| `searchBoostScore` | Long | ?좏깮 | 寃??媛以묒튂 ?먯닔 |

### 2.5 寃利?議곌굔

| ?꾨뱶 | 議곌굔 |
|---|---|
| `name` | 1???댁긽 30???댄븯 |
| `description` | 1000???댄븯 |
| `quantity` | 0蹂대떎 而ㅼ빞 ??|
| `price` | 1???댁긽 32???댄븯, ?レ옄 ?뺤떇, 0蹂대떎 而ㅼ빞 ??|
| `categories` | 32???댄븯 |
| `coverImageKey` | 1???댁긽 512???댄븯 |
| `imageKeyList` | 理쒕? 20媛? 媛??붿냼 1???댁긽 512???댄븯 |
| `certificateKeyList` | 理쒕? 20媛? 媛??붿냼 1???댁긽 512???댄븯 |
| `images` | 理쒕? 20媛?|
| `certificates` | 理쒕? 20媛?|
| `productTags` | 理쒖냼 1媛? 理쒕? 3媛?|

### 2.6 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "status": "REVIEW_PENDING"
  }
}
```

---

## 3. ?곹뭹 ?곸꽭 議고쉶 API

### 3.1 湲곕낯 ?뺣낫

```http
GET /v1/products/{id}
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `get-product-details-adapters` |
| Handler | `GetProductDetailsHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | `StandardResponse<GetProductResponse>` |

### 3.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | 議고쉶???곹뭹 ID |

### 3.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 3.4 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "name": "?곹뭹紐?,
    "description": "?곹뭹 ?ㅻ챸",
    "quantity": 10,
    "price": "12000",
    "status": "ON_SALE",
    "categories": "EMOJI",
    "coverImageKey": "products/cover.png",
    "imageKeyList": [
      "products/image-1.png"
    ],
    "productTags": [
      "CUTE",
      "FUNNY"
    ],
    "searchable": true,
    "searchBoostScore": 10
  }
}
```

---

## 4. ?곹뭹 ?붿빟 紐⑸줉 議고쉶 API

### 4.1 湲곕낯 ?뺣낫

```http
GET /v1/products/summarized
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `get-product-summary-page-adapters` |
| Handler | `GetProductSummaryPageHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | `StandardResponse<PageResult<GetSummarizedProductResponse>>` |

### 4.2 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 4.3 QueryString Parameters

```http
GET /v1/products/summarized?cursor=xxx&size=20&status=ON_SALE&mine=true
```

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `cursor` | String | ?좏깮 | 而ㅼ꽌 湲곕컲 ?섏씠吏 議고쉶??cursor |
| `size` | String / Number | ?좏깮 | ?섏씠吏 ?ш린 |
| `mine` | String | ?좏깮 | ???곹뭹留?議고쉶?좎? ?щ? |
| `status` | String | ?좏깮 | ?곹뭹 ?곹깭 |
| `index` | String | ?좏깮 | 議고쉶 ?몃뜳??|
| `asc` | String | ?좏깮 | ?ㅻ쫫李⑥닚 ?щ? |
| `statusPrefix` | String | ?좏깮 | ?곹깭 Prefix 議곌굔 |
| `name` | String | ?좏깮 | ?곹뭹紐?議곌굔 |
| `namePrefix` | String | ?좏깮 | ?곹뭹紐?Prefix 議곌굔 |
| `priceFrom` | String | ?좏깮 | 理쒖냼 媛寃?|
| `priceTo` | String | ?좏깮 | 理쒕? 媛寃?|
| `createdFrom` | String | ?좏깮 | ?앹꽦???쒖옉 議곌굔 |
| `createdTo` | String | ?좏깮 | ?앹꽦??醫낅즺 議곌굔 |
| `updatedFrom` | String | ?좏깮 | ?섏젙???쒖옉 議곌굔 |
| `updatedTo` | String | ?좏깮 | ?섏젙??醫낅즺 議곌굔 |

### 4.4 QueryString 寃利?議곌굔

| ?꾨뱶 | 議곌굔 |
|---|---|
| `cursor` | 媛믪씠 ?덉쑝硫?而ㅼ꽌 ?뚯꽌媛 泥섎━?????덈뒗 ?뺤떇 |
| `size` | 媛믪씠 ?덉쑝硫??レ옄 ?뺤떇 |
| `mine` | 媛믪씠 ?덉쑝硫?boolean?쇰줈 ?댁꽍 媛?ν븳 ?뺤떇 |
| `asc` | 媛믪씠 ?덉쑝硫?boolean?쇰줈 ?댁꽍 媛?ν븳 ?뺤떇 |
| `priceFrom` | 媛믪씠 ?덉쑝硫??レ옄 ?뺤떇 |
| `priceTo` | 媛믪씠 ?덉쑝硫??レ옄 ?뺤떇 |
| `createdFrom`, `createdTo` | 媛믪씠 ?덉쑝硫??좎쭨/?쒓컙 ?꾪꽣濡??댁꽍 媛?ν븳 ?뺤떇 |
| `updatedFrom`, `updatedTo` | 媛믪씠 ?덉쑝硫??좎쭨/?쒓컙 ?꾪꽣濡??댁꽍 媛?ν븳 ?뺤떇 |

### 4.5 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "items": [
      {
        "id": "product-001",
        "name": "?곹뭹紐?,
        "description": "?곹뭹 ?ㅻ챸",
        "price": "12000",
        "categories": "EMOJI",
        "ownerNickname": "seller",
        "createdAt": "2026-06-02T00:00:00Z",
        "certificateKeyList": [
          "products/cert-1.png"
        ],
        "imageKeyList": [
          "products/image-1.png"
        ],
        "coverImageKey": "products/cover.png",
        "certVisibility": true
      }
    ],
    "nextCursor": "next-cursor-value",
    "hasNext": true
  }
}
```

### 4.6 ?묐떟 Item ?꾨뱶

| ?꾨뱶 | ???| ?ㅻ챸 |
|---|---:|---|
| `id` | String | ?곹뭹 ID |
| `name` | String | ?곹뭹紐?|
| `description` | String | ?곹뭹 ?ㅻ챸 |
| `price` | BigDecimal | ?곹뭹 媛寃?|
| `categories` | ProductCategory | ?곹뭹 移댄뀒怨좊━ |
| `ownerNickname` | String | ?곹뭹 ?뚯쑀???됰꽕??|
| `createdAt` | String | ?곹뭹 ?앹꽦 ?쒓컖 |
| `certificateKeyList` | List<String> | ?몄쬆??S3 Key 紐⑸줉 |
| `imageKeyList` | List<String> | ?대?吏 S3 Key 紐⑸줉 |
| `coverImageKey` | String | ????대?吏 S3 Key |
| `certVisibility` | boolean | ?몄쬆???몄텧 ?щ? |

---

## 6. ?곹뭹紐?以묐났 ?뺤씤 API

### 6.1 湲곕낯 ?뺣낫

```http
GET /v1/products/name/duplicate
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `check-product-name-availability-adapters` |
| Handler | `CheckProductNameAvailabilityHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | `StandardResponse<String>` |

### 6.2 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 6.3 QueryString Parameters

```http
GET /v1/products/name/duplicate?productName=?곹뭹紐?
```

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `productName` | String | ?꾩닔 | 以묐났 ?뺤씤???곹뭹紐?|

### 6.4 QueryString 寃利?議곌굔

| ?꾨뱶 | 議곌굔 |
|---|---|
| `productName` | blank 遺덇? |

### 6.5 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": "?대떦 ?곹뭹紐낆쓣 ?ъ슜?????덉뒿?덈떎."
}
```

---

## 7. ?곹뭹 ?섏젙 API

### 7.1 湲곕낯 ?뺣낫

```http
PATCH /v1/products/{id}
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `patch-product-adapters` |
| Handler | `PatchProductHandler` |
| ?몄쬆 | ?꾩슂 |
| 沅뚰븳 | `SELLER` ?먮뒗 `ADMIN` |
| ?붿껌 Body | JSON |
| ?묐떟 Body | `StandardResponse<PatchProductResponse>` |

### 7.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | ?섏젙???곹뭹 ID |

### 7.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 7.4 ?붿껌 Body

```json
{
  "name": "?섏젙 ?곹뭹紐?,
  "description": "?섏젙 ?곹뭹 ?ㅻ챸",
  "quantity": 20,
  "price": "15000",
  "categories": "EMOJI",
  "coverImageKey": "products/cover-new.png",
  "imageKeyList": [
    "products/cover-new.png",
    "products/image-2.png"
  ],
  "certificateKeyList": [
    "products/cert-1.png"
  ],
  "images": [
    {
      "key": "products/cover-new.png",
      "filename": "cover-new.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "certificates": [
    {
      "key": "products/cert-1.png",
      "filename": "cert-1.png",
      "mimeType": "image/png",
      "size": 12345
    }
  ],
  "isCertVisibility": true,
  "productTags": [
    "CUTE",
    "FUNNY"
  ],
  "searchable": true,
  "searchBoostScore": 20
}
```

### 7.5 ?붿껌 ?꾨뱶

| ?꾨뱶 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `name` | String | ?좏깮 | ?곹뭹紐?|
| `description` | String | ?좏깮 | ?곹뭹 ?ㅻ챸 |
| `quantity` | Long | ?좏깮 | ?곹뭹 ?섎웾 |
| `price` | String | ?좏깮 | ?곹뭹 媛寃? 議댁옱?섎㈃ BigDecimal濡?蹂??|
| `categories` | String | ?좏깮 | ?곹뭹 移댄뀒怨좊━ |
| `coverImageKey` | String | ?좏깮 | ????대?吏 S3 Key |
| `imageKeyList` | List<String> | ?좏깮 | ?대?吏 S3 Key 紐⑸줉 |
| `certificateKeyList` | List<String> | ?좏깮 | ?몄쬆??S3 Key 紐⑸줉 |
| `images` | List<S3ObjectMeta> | ?좏깮 | ?대?吏 硫뷀??곗씠??紐⑸줉 |
| `certificates` | List<S3ObjectMeta> | ?좏깮 | ?몄쬆??硫뷀??곗씠??紐⑸줉 |
| `isCertVisibility` | Boolean | ?좏깮 | ?몄쬆???몄텧 ?щ? |
| `productTags` | List<String> | ?좏깮 | ?곹뭹 ?쒓렇 紐⑸줉 |
| `searchable` | Boolean | ?좏깮 | 寃???몄텧 ?щ? |
| `searchBoostScore` | Long | ?좏깮 | 寃??媛以묒튂 ?먯닔 |

### 7.6 寃利?議곌굔

| ?꾨뱶 | 議곌굔 |
|---|---|
| `name` | 1???댁긽 80???댄븯 |
| `description` | 1000???댄븯 |
| `quantity` | 0蹂대떎 而ㅼ빞 ??|
| `price` | 1???댁긽 32???댄븯, 議댁옱?섎㈃ ?レ옄 ?뺤떇, 0蹂대떎 而ㅼ빞 ??|
| `categories` | 32???댄븯 |
| `coverImageKey` | 1???댁긽 512???댄븯 |
| `imageKeyList` | 理쒕? 20媛? 媛??붿냼 1???댁긽 512???댄븯 |
| `certificateKeyList` | 理쒕? 20媛? 媛??붿냼 1???댁긽 512???댄븯 |
| `images` | 理쒕? 20媛?|
| `certificates` | 理쒕? 20媛?|
| `coverImageKey` | 媛믪씠 ?덉쑝硫?`imageKeyList` ?덉뿉 ?ы븿?섏뼱????|
| `productTags` | 媛믪씠 ?덉쑝硫?理쒖냼 1媛? 理쒕? 3媛?|

### 7.7 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "name": "?섏젙 ?곹뭹紐?,
    "status": "ON_SALE"
  }
}
```

---

## 8. ?곹뭹 ?쒓렇 ?섏젙 API

### 8.1 湲곕낯 ?뺣낫

```http
PATCH /v1/products/{id}/tags
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `patch-product-tags-adapters` |
| Handler | `PatchProductTagsHandler` |
| ?몄쬆 | ?꾩슂 |
| 沅뚰븳 | `SELLER` |
| ?붿껌 Body | JSON |
| ?묐떟 Body | `StandardResponse<PatchProductTagsResponse>` |

### 8.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | ?쒓렇瑜??섏젙???곹뭹 ID |

### 8.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

### 8.4 ?붿껌 Body

```json
{
  "productTags": [
    "CUTE",
    "FUNNY",
    "TRENDING"
  ]
}
```

### 8.5 ?붿껌 ?꾨뱶

| ?꾨뱶 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `productTags` | List<String> | ?꾩닔 | 蹂寃쏀븷 ?곹뭹 ?쒓렇 紐⑸줉 |

### 8.6 寃利?議곌굔

| ?꾨뱶 | 議곌굔 |
|---|---|
| `productTags` | 理쒖냼 1媛? 理쒕? 3媛?|

### 8.7 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "productTags": [
      "CUTE",
      "FUNNY",
      "TRENDING"
    ]
  }
}
```

---

## 9. ?곹뭹 ?뱀씤 API

### 9.1 湲곕낯 ?뺣낫

```http
PATCH /v1/products/{id}/approve
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `approve-product-adapters` |
| Handler | `ApproveProductHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | `StandardResponse<ApproveRejectProductResponse>` |

### 9.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | ?뱀씤???곹뭹 ID |

### 9.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 9.4 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "status": "ON_SALE",
    "updatedAt": "2026-06-02T00:00:00Z",
    "message": "?대떦 ?곹뭹 ?먮ℓ瑜??뱀씤?섏??듬땲?? "
  }
}
```

---

## 10. ?곹뭹 諛섎젮 API

### 10.1 湲곕낯 ?뺣낫

```http
PATCH /v1/products/{id}/reject
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `reject-product-adapters` |
| Handler | `RejectProductHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | `StandardResponse<ApproveRejectProductResponse>` |

### 10.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | 諛섎젮???곹뭹 ID |

### 10.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 10.4 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "id": "product-001",
    "status": "REJECTED",
    "updatedAt": "2026-06-02T00:00:00Z",
    "message": "?대떦 ?곹뭹 ?먮ℓ瑜?嫄곗젅?섏??듬땲??"
  }
}
```

---

## 11. ?곹뭹 ?뚰봽????젣 API

### 11.1 湲곕낯 ?뺣낫

```http
PATCH /v1/products/{id}/soft-delete
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `soft-delete-product-adapters` |
| Handler | `SoftDeleteProductHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | ?놁쓬 |

### 11.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | ?뚰봽????젣???곹뭹 ID |

### 11.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 11.4 ?깃났 ?묐떟

```http
204 No Content
```

---

## 12. ?곹뭹 蹂듦뎄 API

### 12.1 湲곕낯 ?뺣낫

```http
PATCH /v1/products/{id}/restore
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `restore-product-adapters` |
| Handler | `RestoreProductHandler` |
| ?몄쬆 | ?꾩슂 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | ?놁쓬 |

### 12.2 Path Parameter

| ?대쫫 | ???| ?꾩닔 ?щ? | ?ㅻ챸 |
|---|---:|---:|---|
| `id` | String | ?꾩닔 | 蹂듦뎄???곹뭹 ID |

### 12.3 ?붿껌 Header

```http
Authorization: Bearer {accessToken}
```

### 12.4 ?깃났 ?묐떟

```http
204 No Content
```

---

## 13. ?곹뭹 ?ъ뒪 泥댄겕 API

### 13.1 湲곕낯 ?뺣낫

```http
GET /v1/products/health
```

| ??ぉ | 媛?|
|---|---|
| Lambda Function Name | `health-check-product-adapters` |
| Handler | `HealthCheckProductHandler` |
| ?몄쬆 | Handler 湲곗? ?몄쬆 ?놁쓬 |
| ?붿껌 Body | ?놁쓬 |
| ?묐떟 Body | `StandardResponse<Map<String, Object>>` |

### 13.2 ?깃났 ?묐떟 ?덉떆

```json
{
  "ok": true,
  "data": {
    "status": "ok",
    "service": "product",
    "env": "dev",
    "ts": "2026-06-02T00:00:00Z"
  }
}
```

---

## 14. ?대? ?대깽??Handler

?꾨옒 Handler??HTTP API媛 ?꾨땲???대? ?대깽??泥섎━?⑹씠??

### 14.1 ProductDraftCreatedStreamHandler

| ??ぉ | 媛?|
|---|---|
| Trigger | DynamoDB Stream |
| Handler | `ProductDraftCreatedStreamHandler` |
| Converter | `ProductDraftCreatedStreamCommandConverter` |
| Service | `ProductEventApplicationServiceV1.publishDraftCreated(...)` |
| ??븷 | Product Draft ?앹꽦 ?대깽??以?`REVIEW_PENDING` ?곹깭??Insert ?대깽?몃? 異붿텧?섏뿬 Queue 諛쒗뻾 Command濡?蹂??|

### 14.2 ProductDraftCreatedConsumeHandler

| ??ぉ | 媛?|
|---|---|
| Trigger | SQS |
| Handler | `ProductDraftCreatedConsumeHandler` |
| Converter | `ProductDraftCreatedConsumeConverter` |
| Service | `ProductEventApplicationServiceV1.consumeDraftCreated(...)` |
| ??븷 | Queue 硫붿떆吏瑜?`ProductDraftCreatedQueueMessage`濡???쭅?ы솕 ???곹뭹 珥덉븞 ?앹꽦 ?대깽???뚮퉬 |
| ?ㅽ뙣 泥섎━ | ?ㅽ뙣??SQS Message ID瑜?`SQSBatchResponse.BatchItemFailure`濡?諛섑솚 |

---

## 15. 沅뚰븳 ?붿빟

| API | ?몄쬆 | Handler 湲곗? 沅뚰븳 泥댄겕 |
|---|---:|---|
| `POST /v1/products/drafts` | ?꾩슂 | sub 議댁옱 ?щ? |
| `GET /v1/products/{id}` | ?꾩슂 | sub 議댁옱 ?щ? |
| `GET /v1/products/summarized` | ?꾩슂 | sub 議댁옱 ?щ? |
| `GET /v1/products/search` | ?놁쓬 | ?놁쓬 |
| `GET /v1/products/name/duplicate` | ?꾩슂 | sub 議댁옱 ?щ? |
| `PATCH /v1/products/{id}` | ?꾩슂 | `SELLER` ?먮뒗 `ADMIN` |
| `PATCH /v1/products/{id}/tags` | ?꾩슂 | `SELLER` |
| `PATCH /v1/products/{id}/approve` | ?꾩슂 | sub 議댁옱 ?щ? |
| `PATCH /v1/products/{id}/reject` | ?꾩슂 | sub 議댁옱 ?щ? |
| `PATCH /v1/products/{id}/soft-delete` | ?꾩슂 | sub 議댁옱 ?щ? |
| `PATCH /v1/products/{id}/restore` | ?꾩슂 | sub 議댁옱 ?щ? |
| `GET /v1/products/health` | ?놁쓬 | ?놁쓬 |

---

## 16. ?뺣━ ?ъ씤??

?꾩옱 Product API???ш쾶 ??洹몃９?쇰줈 ?섎돏??

### 16.1 ?곹뭹 ?앹꽦/?섏젙 怨꾩뿴

- `POST /v1/products/drafts`
- `PATCH /v1/products/{id}`
- `PATCH /v1/products/{id}/tags`

### 16.2 ?곹뭹 議고쉶/寃??怨꾩뿴

- `GET /v1/products/{id}`
- `GET /v1/products/summarized`
- `GET /v1/products/search`
- `GET /v1/products/name/duplicate`

### 16.3 ?곹뭹 ?곹깭 ?꾩씠 怨꾩뿴

- `PATCH /v1/products/{id}/approve`
- `PATCH /v1/products/{id}/reject`
- `PATCH /v1/products/{id}/soft-delete`
- `PATCH /v1/products/{id}/restore`

### 16.4 ?댁쁺/?대깽??怨꾩뿴

- `GET /v1/products/health`
- `ProductDraftCreatedStreamHandler`
- `ProductDraftCreatedConsumeHandler`

---

## 17. 二쇱쓽 ?ы빆

`approve`, `reject`, `soft-delete`, `restore` Handler???꾩옱 Handler 肄붾뱶 湲곗??쇰줈??`sub` 議댁옱 ?щ?瑜?吏곸젒 ?뺤씤?섍굅??App 怨꾩링?쇰줈 ?꾨떖?섎뒗 ?뺥깭??

`approve`, `reject` API??愿由ъ옄 沅뚰븳 寃利앹? `ApproveRejectProductApplicationServiceImplV1`?먯꽌 `userQueryOutboundPort.validAdminRole(sub)` ?몄텧濡??섑뻾?쒕떎. Handler??role 媛믪쓣 吏곸젒 ?뺤씤?섏? ?딄퀬 `sub`? ?곹뭹 ID, ?뱀씤 ?щ?留?`ApproveRejectProductRequest`濡??꾨떖?쒕떎.

`PATCH /v1/products/{id}`??Handler?먯꽌 `AuthClaims.extractRole(...)`濡?role??異붿텧?섍퀬 `SELLER` ?먮뒗 `ADMIN`?몄? 寃利앺븳??

?먰븳 `GET /v1/products/search`? `GET /v1/products/health`??Handler 湲곗? ?몄쬆 寃利앹씠 ?녿떎. 怨듦컻 API濡????섎룄媛 ?꾨땲?쇰㈃ JWT Authorizer ?먮뒗 Handler ?대? ?몄쬆 寃利?異붽?媛 ?꾩슂?섎떎.

---

## 18. Error Code ?붿빟

`ProductExceptionCode` 湲곗??쇰줈 ?묒꽦?쒕떎.

| Code | HTTP Status | Message |
|---|---:|---|
| `PRODUCT-001` | 404 | ?대떦 ?곹뭹??李얠쓣 ???놁뒿?덈떎. |
| `PRODUCT-002` | 400 | custom message |
| `PRODUCT-003` | 400 | custom message |
| `PRODUCT-004` | 400 | ?꾩옱 ?곹뭹? ?먮ℓ 以묒씠吏 ?딆뒿?덈떎. |
| `PRODUCT-005` | 400 | ?꾩옱 ?곹뭹???ш퀬?됰낫????留롮씠 ?붿껌?섏??듬땲?? |
| `PRODUCT-006` | 400 | 以묐났?섎뒗 ?곹뭹紐낆씠 議댁옱?⑸땲?? |
| `PRODUCT-007` | 403 | ?대떦 ?곹뭹??二쇱씤怨?濡쒓렇?명븳 ?щ엺? ?쇱튂?섏? ?딆뒿?덈떎. |
| `PRODUCT-008` | 500 | ?대떦 ?곹뭹???뚯씠釉??대쫫???깅줉?섏? ?딆븯?듬땲?? |
| `PRODUCT-009` | 500 | ?대떦 ?곹뭹??DDB ?대씪?댁뼵?몄? ?곌껐?섏? ?딆븯?듬땲?? |
| `PRODUCT-010` | 400 | ?대떦 ?곹뭹? ?섏젙?????녿뒗 ?곹깭?낅땲?? |
| `PRODUCT-011` | 400 | 吏?먰븯吏 ?딅뒗 ?곹뭹 ?쒓렇?낅땲?? |
| `PRODUCT-012` | 400 | ?곹뭹????젣???곹깭媛 ?꾨떃?덈떎. |
| `PRODUCT-013` | 400 | ?대? ??젣???곹뭹?낅땲?? |
| `PRODUCT-014` | 400 | ?곹뭹 ??젣/蹂듭썝 ?붿껌 ?뺣낫媛 ?꾩슂?⑸땲?? |
| `PRODUCT-015` | 400 | ?곹뭹 ??젣/蹂듭썝 ?붿껌???뺣낫媛 ?꾩슂?⑸땲?? |
| `PRODUCT-016` | 404 | ??젣/蹂듭썝???곹뭹 ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎. |
| `PRODUCT-017` | 400 | ?곹뭹 ??젣/蹂듭썝 ?붿껌 ?쒓컙???꾩슂?⑸땲?? |
| `PRODUCT-018` | 400 | ?곹뭹 ?뚯쑀???뺣낫媛 ?꾩슂?⑸땲?? |
| `PRODUCT-019` | 400 | ?붿껌???앸퀎 ?뺣낫媛 ?꾩슂?⑸땲?? |
| `PRODUCT-020` | 403 | ?꾩옱 ??븷濡쒕뒗 ?곹뭹 ??젣/蹂듭썝???붿껌?????놁뒿?덈떎. |
| `PRODUCT-021` | 400 | ?곹뭹 ?곹깭 蹂寃?吏곹썑?먮뒗 ??젣/蹂듭썝???ㅼ떆 ?붿껌?????놁뒿?덈떎. |
| `PRODUCT-022` | 400 | ?꾩옱 ?곹뭹 ?곹깭?먯꽌????젣?????놁뒿?덈떎. |
| `PRODUCT-023` | 400 | ?꾩옱 ?곹뭹 ?곹깭?먯꽌??蹂듭썝?????놁뒿?덈떎. |
| `PRODUCT-024` | 400 | ?곹뭹??蹂듭썝?섍린 ?꾪븳 ?댁쟾 ?곹깭 ?뺣낫媛 ?꾩슂?⑸땲?? |
| `PRODUCT-025` | 400 | ?곹뭹??蹂듭썝?????녿뒗 ?댁쟾 ?곹깭?낅땲?? |
| `PRODUCT-026` | 409 | ?곹뭹 ?뺣낫媛 ?대? 蹂寃쎈릺?덉뒿?덈떎. ?ㅼ떆 議고쉶 ???붿껌?댁＜?몄슂. |
| `PRODUCT-027` | 409 | ?곹뭹 ?곹깭 蹂寃?議곌굔??留뚯”?섏? ?딆뒿?덈떎. |
| `PRODUCT-028` | 400 | ?곹뭹 ?곹깭 ?뺣젹???뺣낫媛 ?꾩슂?⑸땲?? |
| `PRODUCT-029` | 400 | 吏?먰븯吏 ?딅뒗 ?곹뭹 寃??Provider?낅땲?? |
| `PRODUCT-030` | 400 | custom message |
| `PRODUCT-031` | 400 | custom message |
| `PRODUCT-032` | 403 | ?곹뭹???앹꽦??沅뚰븳???놁뒿?덈떎. |
| `PRODUCT-033` | 403 | ?곹뭹???섏젙??沅뚰븳???놁뒿?덈떎. |

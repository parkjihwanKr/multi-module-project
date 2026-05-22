# Create Emoji Pack API

## API

```text
POST /v1/emojis
Lambda Function: create-emoji-pack-adapters
Handler: CreateEmojiPackHandler
```

이 API는 사용자가 이모지 팩 생성 요청을 보내면, 이미지 파일 등록 계약을 먼저 처리한 뒤 이모지 팩 도메인 데이터를 DynamoDB에 저장한다.

---

## Related Code

```text
Handler
- emoji/adapters/lambda/src/main/java/com/memecommerce/emoji/adapters/lambda/CreateEmojiPackHandler.java

API
- emoji/api/emoji-api/src/main/java/com/memecommerce/emotion/api/dto/EmojiRequestDto.java
- emoji/api/emoji-api/src/main/java/com/memecommerce/emotion/api/converter/EmojiApiConverter.java

Port
- emoji/port/emoji-port/src/main/java/com/memecommerce/emoji/port/usecase/request/CreateEmojiPackRequest.java
- emoji/port/emoji-port/src/main/java/com/memecommerce/emoji/port/usecase/response/CreateEmojiPackResponse.java

App
- emoji/app/emoji-app/src/main/java/com/memecommerce/emoji/app/CreateEmojiApplicationServiceImplV1.java

Infra
- emoji/infra/emoji-infra/src/main/java/com/memecommerce/emoji/infra/service/EmojiCommandServiceImplV1.java
- emoji/infra/emoji-infra/src/main/java/com/memecommerce/emoji/infra/repository/EmojiAtomicRepositoryImplV1.java
```

---

## Request Body

Handler는 request body를 `EmojiRequestDto.CreateOneDto`로 파싱한다.

```json
{
  "name": "sample emoji pack",
  "description": "sample description",
  "isDerivative": false,
  "images": [
    {
      "fileKey": "private/emoji/tmp/sample.png",
      "originalFilename": "sample.png",
      "mimeType": "image/png",
      "size": 102400,
      "isPrimary": true
    }
  ]
}
```

`mimeType`은 `contentType` alias로도 받을 수 있다.

---

## DTO Validation

`CreateOneDto` 검증 규칙은 다음과 같다.

```text
name
- required
- max 20

description
- required
- max 100

isDerivative
- required

images
- required
- min 1
- max 10
```

`ImageDto` 검증 규칙은 다음과 같다.

```text
fileKey
- required
- max 500

originalFilename
- required
- max 255

mimeType
- required
- image/png, image/jpeg, image/jpg, image/webp, image/gif

size
- required
- min 1
- max 10MB

isPrimary
- required
```

---

## Success Flow

![Create Emoji Pack Success Flow](assets/create-emoji-pack-success-flow.png)

---

## Success Response

Handler는 현재 `CreateEmojiPackResponse`를 `StandardResponse.ok(...)`로 감싼 뒤 `ApiSuccessResponses.ok(...)`에 전달한다.

응답 payload의 주요 필드는 다음과 같다.

```text
id
name
description
status
ownerSub
createdAt
updatedAt
emojiImageRefs
```

생성 직후 `status`는 `EmojiFactory`와 domain 생성 정책을 따른다.

---

## Failure Flow

### Missing Auth

```text
1. AuthClaims.extractSub(httpRequest)가 null 또는 blank를 반환한다.
2. Handler가 ApiErrorResponses.forbidden(...)을 반환한다.
```

현재 에러 코드는 다음 값으로 반환된다.

```text
code: UNAUTHORIZED
message: EmojiPack 생성 권한이 없습니다.
```

### Invalid Request Body / DTO Validation

```text
1. body 역직렬화가 실패하거나 DTO validation이 실패한다.
2. DTO validation 실패는 ApiErrorResponses.badRequest(...)로 반환한다.
3. validation message는 ValidationMessages.joinMessages(violations)로 합친다.
```

DTO validation 실패 시 현재 에러 코드는 다음 값을 사용한다.

```text
code: ErrorCode.VALID_ERROR.getCode()
```

### Request Object Validation

```text
1. EmojiApiConverter.toCreateRequest(sub, dto)가 CreateEmojiPackRequest.of(...)를 호출한다.
2. CreateEmojiPackRequest 생성자에서 sub, name, description을 ValidationAssert로 검증한다.
3. emojiImageRequests가 null 또는 empty면 EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE)을 던진다.
```

현재 Handler는 `BusinessException`을 별도로 catch하지 않고 `Exception`으로 처리하므로, 이 예외도 최종적으로 badRequest 공통 메시지로 변환된다.

### Primary Image Conflict

```text
1. EmojiCommandServiceImplV1.normalizePrimaryImageRefs(...)가 primary image 개수를 센다.
2. primary image가 2개 이상이면 EmojiCustomException(EmojiExceptionCode.PRIMARY_IMAGE_MUST_BE_ONE)을 던진다.
3. primary image가 0개이면 첫 번째 이미지를 primary로 자동 보정한다.
```

현재 Handler에서는 이 예외도 `Exception` catch로 들어간다.

### Duplicate ID / DynamoDB Conflict

```text
1. EmojiAtomicRepositoryImplV1.create(...)가 PutItem을 실행한다.
2. conditionExpression attribute_not_exists(id)가 실패하면 ConditionalCheckFailedException이 발생한다.
3. repository가 EmojiCustomException(EmojiExceptionCode.CONFLICT)로 변환한다.
4. 현재 Handler에서는 Exception catch로 들어가 badRequest 공통 메시지를 반환한다.
```

### DynamoDB Error

```text
1. DynamoDB 처리 중 DynamoDbException이 발생한다.
2. repository가 EmojiCustomException(EmojiExceptionCode.DDB_ERROR)로 변환한다.
3. 현재 Handler에서는 Exception catch로 들어가 badRequest 공통 메시지를 반환한다.
```

### Current Fallback Error

현재 `CreateEmojiPackHandler`의 최종 fallback은 다음과 같다.

```text
catch (Exception e)
  -> ApiErrorResponses.badRequest(
       ErrorCode.BAD_REQUEST.getCode(),
       "EmojiPack 생성 처리 중 오류가 발생했습니다.",
       t0
     )
```

---

## Recommended Failure Handling

루트 `AGENTS.md`와 `emoji/AGENTS.md` 기준으로는 Handler에서 `BusinessException` catch를 명시하는 것이 좋다.

권장 흐름은 다음과 같다.

```text
1. BusinessException
   -> ApiErrorResponses.from(exception)

2. DTO validation error
   -> ApiErrorResponses.badRequest(ErrorCode.VALID_ERROR.getCode(), joinedMessages, t0)

3. unauthorized / forbidden
   -> ApiErrorResponses.forbidden(...)

4. unexpected Exception
   -> 공통 internal server error 정책 또는 현재 fallback 정책
```

이 API를 수정할 때는 domain/app/infra에서 발생한 `EmojiCustomException`이 generic badRequest로 뭉개지지 않도록 `BusinessException` 처리 분리를 우선 검토한다.

---

## Side Effects

성공 시 다음 side effect가 발생한다.

```text
1. file BC를 통해 emoji image file metadata가 생성된다.
2. emoji DynamoDB table에 EmojiPack item이 생성된다.
```

주의할 점은 file 생성 이후 emoji 저장이 실패할 수 있다는 것이다. 현재 create flow에는 file 생성 성공 후 emoji 저장 실패에 대한 보상 처리 문맥이 명시되어 있지 않다. 이 API를 보강할 때는 file cleanup, outbox, 재시도 가능 상태 중 어떤 전략을 사용할지 별도로 검토한다.

---

## Contract Notes

```text
- Handler는 app layer에 CreateEmojiPackRequest 하나만 넘긴다.
- app layer는 StandardResponse를 알지 않는다.
- 이미지 파일 저장/검증은 file BC port를 통해 처리한다.
- 사용자 파일 소유자 정보는 user BC port를 통해 조회한다.
- repository create는 conditionExpression으로 중복 ID 저장을 방지한다.
- primary image가 없으면 첫 번째 이미지를 primary로 자동 지정한다.
- primary image가 2개 이상이면 도메인 예외를 발생시킨다.
```

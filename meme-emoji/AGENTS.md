# Meme Emoji AGENTS.md

## Scope

이 문서는 `:meme-emoji` bounded context 전용 작업 지침이다.

```text
/multi-module-project/meme-emoji
  adapters/lambda
  api/meme-emoji-api
  app/meme-emoji-app
  domain/meme-emoji-domain
  infra/meme-emoji-infra
  port/meme-emoji-port
  wiring/meme-emoji-wiring
```

루트 `AGENTS.md` 규칙을 우선 따르고, 이 파일은 `meme-emoji` 모듈 안에서 더 구체적인 판단 기준으로 사용한다.

---

## Current Domain Shape

`meme-emoji`는 meme과 emoji pack을 조합해 판매 가능한 meme emoji pack을 만들고, 초안 생성, 최종 이미지 제출, 검수, 결제 확정, 조회, 수정, 삭제/복원을 처리한다.

주요 도메인 객체는 다음을 기준으로 한다.

```text
MemeEmojiPack
MemeEmojiImageRef
MemeEmojiStatus
MemeEmojiReason
MemeEmojiApprovalActor
MemeEmojiImageRefStatus
```

`meme-emoji`는 여러 BC를 조합하는 성격이 강하므로, 다른 BC entity 전체에 직접 의존하지 말고 각 BC의 outbound port와 snapshot/result 계약을 사용한다.

주요 외부 BC 포트는 다음을 기준으로 한다.

```text
MemeQueryOutboundPortV1
EmojiQueryOutboundPortV1
UserQueryOutboundPortV1
FileOutboundPortV1
PaymentCommandOutboundPortV1
NotificationCommandOutboundPortV1
```

---

## Module Responsibility

### domain/meme-emoji-domain

도메인 상태와 상태 전이 기준을 둔다.

```text
- MemeEmojiPack entity
- MemeEmojiImageRef entity
- MemeEmojiStatus, MemeEmojiReason, MemeEmojiApprovalActor enum
- MemeEmojiFactory
- MemeEmojiCustomException, MemeEmojiExceptionCode
- DynamoDB attribute converter
```

도메인 객체에는 setter를 추가하지 않는다. 상태 전이 가능 여부처럼 MemeEmoji 자체 규칙에 가까운 로직은 domain method, domain policy, 또는 port usecase support/assert 중 가장 가까운 위치에 둔다.

### port/meme-emoji-port

애플리케이션/인프라 경계 계약을 둔다.

```text
app
  - MemeEmojiApplicationServiceV1
  - Create/Get/Patch/Delete/Submit/Approve/Reject/ConfirmMemeEmojiApplicationServiceV1

service
  - MemeEmojiQueryServiceV1
  - MemeEmojiCommandServiceV1

repository
  - MemeEmojiQueryRepositoryV1
  - MemeEmojiAtomicRepositoryV1

export
  - MemeEmojiQueryOutboundPortV1

policy
  - Create/Get/Patch/Approve/Reject/Confirm/SoftDeleteMemeEmojiPolicy

usecase
  - request / query / command / result / response / snapshot / support
```

전달 객체는 `private final` 필드, 생성자 검증, `static of(...)` 또는 `static from(...)`, getter 스타일을 따른다. setter는 만들지 않는다.

`Command`, `Request`, `Query` 안에 MemeEmoji 비즈니스 규칙이 직접 드러나면 `MemeEmojiAssert` 또는 `MemeEmojiSupport`로 분리한다. 예를 들어 기본 수수료 계산, 이미지 개수 제한, 대표 이미지 1개 규칙, 최종 거절 이미지 필수 규칙은 usecase support/assert에 둔다.

### app/meme-emoji-app

유스케이스 orchestration을 담당한다.

```text
- MemeEmojiApplicationServiceImplV1 facade
- CreateMemeEmojiApplicationServiceImplV1
- SubmitMemeEmojiApplicationServiceImplV1
- ApproveMemeEmojiApplicationServiceImplV1
- RejectMemeEmojiApplicationServiceImplV1
- PatchMemeEmojiApplicationServiceImplV1
- GetMemeEmojiApplicationServiceImplV1
- DeleteMemeEmojiApplicationServiceImplV1
- ConfirmMemeEmojiPaymentApplicationServiceImplV1
- policy/*
- support/*
```

복잡한 조건문을 ApplicationService에 계속 쌓지 말고 `policy` 또는 `support`로 분리한다. ApplicationService는 외부 BC snapshot 조회, 정책 검증, command/query 생성, service 호출, response 변환 흐름을 조립한다.

### infra/meme-emoji-infra

DynamoDB 접근, mapper, validator, outbound 구현을 둔다.

```text
- MemeEmojiQueryRepositoryImplV1
- MemeEmojiAtomicRepositoryImplV1
- MemeEmojiQueryServiceImplV1
- MemeEmojiCommandServiceImplV1
- MemeEmojiQueryOutboundPortImplV1
- MemeEmojiValidator
- MemeEmojiItemMapper / RecordMapper / SummaryQueryMapper
- MemeEmojiDdbConstants
```

Repository는 low-level `DynamoDbClient` 사용을 우선한다. QueryRepository에서는 조회만 처리하고, 상태 변경/부분 수정/조건부 update는 AtomicRepository 경로로 둔다. QueryRepository에서 full table scan을 새로 만들지 않는다.

### api/meme-emoji-api

클라이언트 요청 DTO와 app layer 요청 변환을 둔다.

```text
MemeEmojiRequestDto
MemeEmojiApiConverter
```

DTO 검증은 `jakarta.validation.constraints`를 사용한다. Handler에서 path parameter, session claim, body를 따로 app layer에 넘기지 말고 `MemeEmojiApiConverter`에서 하나의 request 객체로 합친다.

### adapters/lambda

API Gateway HTTP API v2 Lambda Handler를 둔다.

```text
CreateMemeEmojiDraftHandler
SubmitMemeEmojiFinalHandler
GetMemeEmojiHandler
GetMemeEmojiSummaryPageHandler
PatchMemeEmojiHandler
PatchMemeEmojiFinalImageDecisionHandler
ApproveMemeEmojiDraftHandler
ApproveMemeEmojiFinalHandler
RejectMemeEmojiDraftHandler
RejectMemeEmojiFinalHandler
ConfirmMemeEmojiTossPaymentHandler
SoftDeleteMemeEmojiHandler
RestoreMemeEmojiHandler
```

Handler는 요청 파싱, 인증/session claim 추출, DTO 변환, ApplicationService 호출, `StandardResponse` 반환까지만 담당한다. domain, infra 구현체를 직접 참조하지 않는다.

### wiring/meme-emoji-wiring

DI와 싱글턴 캐싱 구성을 둔다.

```text
MemeEmojiWiring
```

공통 AWS client, `Clock`, 다른 BC port는 상위 wiring과의 관계를 먼저 확인한다. wiring은 최소 조립 책임만 가진다.

---

## Route Rules

현재 `meme-emoji` route는 다음 규칙을 따른다.

```text
POST  /v1/meme-emojis/drafts
GET   /v1/meme-emojis/{id}
GET   /v1/meme-emojis/summarized
PATCH /v1/meme-emojis/{id}
PATCH /v1/meme-emojis/{id}/finals
PATCH /v1/meme-emojis/{id}/final
PATCH /v1/meme-emojis/{id}/final/reject
PATCH /v1/meme-emojis/{id}/images/{imageId}
PATCH /v1/meme-emojis/{id}/payment/confirm
PATCH /v1/meme-emojis/drafts/{id}/approve
PATCH /v1/meme-emojis/drafts/{id}/reject
PATCH /v1/meme-emojis/{id}/soft-delete
PATCH /v1/meme-emojis/{id}/restore
```

단건 meme emoji pack path parameter는 `{id}`를 사용한다. 하위 이미지 리소스처럼 별도 리소스 ID가 필요한 경우에만 `{imageId}`를 허용한다.

행위성 route는 `{id}` 뒤에 동사형 하위 경로를 붙인다.

```text
Prefer: /v1/meme-emojis/{id}/restore
Avoid:  /v1/meme-emojis/{id}/restored
```

---

## Handler Rules

Handler 작업 순서는 다음을 따른다.

```text
1. ApiGwV2RequestAdapter 또는 기존 adapter로 HTTP 요청 파싱
2. session/auth claim에서 sub, role 등 필요한 값 추출
3. path parameter `{id}`와 하위 resource id 추출
4. body가 있으면 MemeEmojiRequestDto.* 로 파싱
5. MemeEmojiApiConverter로 app request 생성
6. MemeEmojiApplicationServiceV1 또는 세부 ApplicationService 호출
7. ApiSuccessResponses.ok(response) 반환
8. BusinessException catch 후 ApiErrorResponses.from(exception) 반환
```

`Exception` catch만 두지 말고 `BusinessException` catch를 명시한다.

---

## Handler Process Map

Handler별 연결 프로세스는 다음 형식으로 기록한다.

```text
Handler
- Lambda:
- Route:
- Request DTO:
- Converter:
- ApplicationService:
- Main process:
- Command/Query:
- Repository/Service:
- Response:
- Error handling:
```

### MemeEmoji Creation Process

MemeEmoji 생성은 초안 생성, 초안 승인, 최종안 제출, 최종안 검수, 필요 시 이미지 수정, 최종 승인 순서로 진행한다.

성공 프로세스 1: 최종안이 한 번에 승인되는 흐름

```text
CreateMemeEmojiDraftHandler
  -> ApproveMemeEmojiDraftHandler
  -> SubmitMemeEmojiFinalHandler
  -> ApproveMemeEmojiFinalHandler
```

```text
1. CreateMemeEmojiDraftHandler
   - 특정 사용자가 밈모지 초안을 생성한다.
   - 이모지 일러스트레이터와 관리자에게 초안 검수 요청을 보낸다.
   - Route: POST /v1/meme-emojis/drafts
   - Status: PENDING

2. ApproveMemeEmojiDraftHandler
   - 관리자와 이모지 일러스트레이터가 각각 초안을 승인한다.
   - 한쪽만 승인하면 DRAFT_ADMIN_APPROVED 또는 DRAFT_ILLUSTRATOR_APPROVED 중간 상태가 된다.
   - 두 주체가 모두 승인하면 DRAFT_APPROVED 상태가 되고 최종안 제출 단계로 이동할 수 있다.
   - Route: PATCH /v1/meme-emojis/drafts/{id}/approve

3. SubmitMemeEmojiFinalHandler
   - 이모지 일러스트레이터가 승인된 초안을 토대로 밈 + 이모지 형태의 밈모지 최종안을 생성한다.
   - file BC에 최종 이미지 파일 생성을 요청하고, MemeEmojiImageRef 목록을 저장한다.
   - 관리자와 밈모지 초안 생성자에게 최종안 승인 요청을 보낸다.
   - Route: PATCH /v1/meme-emojis/{id}/finals
   - Status: FINAL_PENDING

4. ApproveMemeEmojiFinalHandler
   - 관리자와 밈모지 초안 생성자가 각각 최종안을 승인한다.
   - 한쪽만 승인하면 FINAL_ADMIN_APPROVED 또는 FINAL_OWNER_APPROVED 중간 상태가 된다.
   - 두 주체가 모두 승인하면 ACTIVE 상태가 된다.
   - Route: PATCH /v1/meme-emojis/{id}/final
```

성공 프로세스 2: 최종안 일부 반려 후 이미지 수정 및 재승인되는 흐름

```text
CreateMemeEmojiDraftHandler
  -> ApproveMemeEmojiDraftHandler
  -> SubmitMemeEmojiFinalHandler
  -> RejectMemeEmojiFinalHandler
  -> PatchMemeEmojiFinalImageDecisionHandler
  -> ApproveMemeEmojiFinalHandler
```

```text
1. CreateMemeEmojiDraftHandler
   - 특정 사용자가 밈모지 초안을 생성한다.
   - Route: POST /v1/meme-emojis/drafts
   - Status: PENDING

2. ApproveMemeEmojiDraftHandler
   - 관리자와 이모지 일러스트레이터가 모두 초안을 승인한다.
   - Status: DRAFT_APPROVED
   - Route: PATCH /v1/meme-emojis/drafts/{id}/approve

3. SubmitMemeEmojiFinalHandler
   - 이모지 일러스트레이터가 최종안을 제출한다.
   - Status: FINAL_PENDING
   - Route: PATCH /v1/meme-emojis/{id}/finals

4. RejectMemeEmojiFinalHandler
   - 관리자 또는 밈모지 초안 생성자가 최종 이미지 중 하나 이상을 반려한다.
   - request에는 반려 이미지 decision과 rejectReason이 포함되어야 한다.
   - 반려된 이미지는 MemeEmojiImageRefStatus.REJECTED로 표시된다.
   - Status: FINAL_REJECTED
   - Route: PATCH /v1/meme-emojis/{id}/final/reject

5. PatchMemeEmojiFinalImageDecisionHandler
   - 실제 Handler 이름은 PatchMemeEmojiFinalImageDecisionHandler이다.
   - 사용자가 언급한 PatchMemeEmojiImageHandler 흐름은 현재 코드에서는 이 Handler와 file BC의 PatchMemeEmojiImageCommand 조합에 해당한다.
   - 관리자 또는 해당 이모지 일러스트레이터가 FINAL_REJECTED 상태의 반려 이미지만 교체할 수 있다.
   - 교체된 이미지는 MemeEmojiImageRefStatus.PENDING으로 되돌아간다.
   - 남은 REJECTED 이미지가 있으면 FINAL_REJECTED를 유지하고, 모두 수정되면 FINAL_PENDING으로 돌아간다.
   - Route: PATCH /v1/meme-emojis/{id}/images/{imageId}

6. ApproveMemeEmojiFinalHandler
   - 수정된 최종안을 관리자와 밈모지 초안 생성자가 다시 검수한다.
   - 모든 이미지 decision이 승인이고 두 주체의 승인이 모두 완료되면 ACTIVE 상태가 된다.
   - Route: PATCH /v1/meme-emojis/{id}/final
```

성공 프로세스 검증 기준:

```text
- ApproveMemeEmojiDraftPolicy는 PENDING, DRAFT_ADMIN_APPROVED, DRAFT_ILLUSTRATOR_APPROVED 상태만 승인 가능하게 한다.
- resolveDraftApproveStatus는 관리자/일러스트레이터 양쪽 승인 여부에 따라 DRAFT_APPROVED를 만든다.
- SubmitMemeEmojiFinalHandler는 create policy를 통해 DRAFT_APPROVED 상태에서 최종안 제출이 가능하도록 검증한다.
- RejectMemeEmojiFinalPolicy는 FINAL_PENDING, FINAL_ADMIN_APPROVED, FINAL_OWNER_APPROVED 상태만 final reject 가능하게 한다.
- RejectMemeEmojiFinalRequest는 하나 이상의 거절 이미지 decision을 요구한다.
- PatchMemeEmojiFinalImageDecisionHandler는 FINAL_REJECTED 상태에서만 반려 이미지를 수정할 수 있다.
- Patch final image 후 남은 REJECTED 이미지가 없으면 FINAL_PENDING으로 되돌아간다.
- ApproveMemeEmojiFinalPolicy는 FINAL_PENDING, FINAL_ADMIN_APPROVED, FINAL_OWNER_APPROVED 상태만 승인 가능하게 한다.
- resolveFinalApproveStatus는 관리자/초안 생성자 양쪽 승인 여부에 따라 ACTIVE를 만든다.
```

실패 프로세스: Exception 처리 흐름

```text
Handler
  -> request parsing / DTO validation
  -> MemeEmojiApiConverter
  -> ApplicationService
  -> Policy / Service / Repository
  -> Exception
  -> ApiErrorResponses.*
```

```text
1. DTO validation 실패
   - 예: 필수 body field 누락, Jakarta validation 제약 위반
   - Handler에서 ApiErrorResponses.badRequest(ErrorCode.VALID_ERROR, ...)로 반환한다.

2. JSON 파싱 또는 잘못된 요청 값
   - IllegalStateException은 ApiErrorResponses.serverError(ErrorCode.INVALID_JSON, ...)로 반환한다.
   - IllegalArgumentException은 ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST, ...)로 반환한다.

3. 비즈니스 규칙 위반
   - 예: 권한 없음, 이미 승인한 주체의 중복 승인, 허용되지 않는 상태 전이, 삭제된 리소스 접근, 필수 이미지 누락
   - ApplicationService, policy, usecase assert/support, repository validator에서 BusinessException 계열로 발생한다.
   - Handler에서 DomainErrorHttpMapper.toStatusCode(...)로 HTTP status를 매핑하고 ApiErrorResponses.customError(...)로 반환한다.

4. DynamoDB 조건 실패 또는 저장 충돌
   - 예: 현재 status가 command의 fromStatus와 다르거나 version condition이 맞지 않는 경우
   - infra repository에서 conflict 또는 domain exception으로 변환해 처리한다.
   - Handler에서는 BusinessException이면 customError, 그 외 예외면 serverError로 반환한다.

5. 알 수 없는 예외
   - Handler 최종 catch에서 ApiErrorResponses.serverError(ErrorCode.SERVER_ERROR, ...)로 반환한다.
```

주의:

```text
- 각 Handler는 요청 파싱, 인증/session claim 추출, DTO 변환, ApplicationService 호출, StandardResponse 반환까지만 담당한다.
- 승인 조건과 상태 전이 가능 여부는 ApplicationService와 policy에서 판단한다.
- 초안 승인은 관리자와 이모지 일러스트레이터의 승인이 모두 필요하다.
- 최종안 승인은 관리자와 밈모지 초안 생성자의 승인이 모두 필요하다.
- 최종안 반려 후 이미지 수정은 FINAL_REJECTED 상태에서만 가능하다.
- 알림 발송은 MemeEmojiNotificationOrchestrator에 위임한다.
```

---

## API Converter Rules

`MemeEmojiApiConverter`는 client-facing DTO와 route/session 값을 app layer request로 합치는 책임을 가진다.

예시:

```text
toCreateDraftRequest(sub, dto)
toCreateRequest(sub, id, dto)
toPatchRequest(sub, id, dto)
toPatchFinalImageRequest(sub, id, imageId, dto)
toApproveDraftRequest(sub, id)
toApproveFinalRequest(sub, id, dto)
toRejectDraftRequest(sub, id, reason)
toRejectFinalRequest(sub, id, dto)
toConfirmPaymentRequest(sub, id, dto)
toDeleteRequest(id, sub, deleted)
toGetRequest(sub, id)
```

새 route를 만들 때 Handler에서 여러 primitive 값을 ApplicationService에 직접 흘리지 않는다. 반드시 request 객체를 만든다.

---

## Application Rules

ApplicationService는 다음 책임을 가진다.

```text
1. request 기본 검증은 request 객체 생성자에 맡긴다.
2. user/meme/emoji/file/payment/notification BC는 port 계약으로만 호출한다.
3. 필요한 snapshot을 조회한다.
4. policy로 권한, 소유자, 상태 전이 가능 여부를 검증한다.
5. command/query를 만들어 service/repository 경계로 전달한다.
6. response로 변환한다.
```

결제 확정은 외부 payment BC가 포함되므로 idempotencyKey와 재시도 가능성을 고려한다. 파일 생성/교체가 섞인 흐름은 file BC 결과와 MemeEmoji 상태 변경의 실패 처리 순서를 명확히 둔다.

---

## Repository / DynamoDB Rules

`MemeEmojiQueryRepository`는 조회 전용이다.

```text
- get
- batch get
- query/page
- projection/snapshot 조회
```

`MemeEmojiAtomicRepository`는 원자적 변경 전용이다.

```text
- create draft
- submit final
- patch
- patch final image
- approve/reject draft
- approve/reject final
- soft-delete / restore
- payment confirm 상태 변경
- version condition이 필요한 update
```

low-level update에서는 `@DynamoDbVersionAttribute` 자동 증가를 기대하지 않는다. 필요한 경우 직접 condition/update expression을 작성한다.

```text
ConditionExpression: ver = :expectedVer
UpdateExpression: SET ver = ver + :one
```

---

## Validation / Support Rules

Request, Query, Command 생성자에서는 기본 검증을 수행한다.

공통 검증은 `ValidationAssert`를 사용하고 인자 순서는 field name을 먼저 둔다.

```java
ValidationAssert.requireNonBlank("id", id);
ValidationAssert.requireNonNull("status", status);
ValidationAssert.requirePositive("size", size);
```

MemeEmoji 특화 규칙은 다음 위치를 우선한다.

```text
MemeEmojiAssert
  - 이미지 요청 개수
  - 대표 이미지 1개
  - final reject에 거절 이미지 필수
  - mine 조회 시 ownerSub 필수
  - 이미지 메타데이터 제한

MemeEmojiSupport
  - 기본 수수료 계산
  - 단순 변환/계산 helper
```

비즈니스 규칙이 request/command 안에서 길게 드러나면 support/assert로 옮긴다. support/assert 내부에서도 외부에 노출할 필요가 없는 세부 로직은 private 메서드로 둔다.

---

## Naming Rules

MemeEmoji 중심 유스케이스 이름을 사용한다.

```text
CreateMemeEmojiDraftRequest
SubmitMemeEmojiFinalsRequest
PatchMemeEmojiRequest
ApproveMemeEmojiDraftCommand
ApproveMemeEmojiFinalCommand
RejectMemeEmojiDraftResponse
ConfirmMemeEmojiPaymentResponse
GetSummarizedMemeEmojiResult
```

이미지 하위 리소스 유스케이스는 `MemeEmojiImage` 또는 `FinalImage` 의미를 명시한다.

```text
PatchMemeEmojiFinalImageRequest
PatchMemeEmojiFinalImageCommand
FinalMemeEmojiImageDecisionRequest
MemeEmojiImageSummarySnapshot
```

조회성 객체는 `Get`을 우선 사용한다. 새 코드에서 `FindMemeEmoji...` 이름을 만들지 않는다.

---

## Response Rules

Handler 응답은 항상 `StandardResponse` 형태로 감싼다.

```java
ApiSuccessResponses.ok(response)
ApiErrorResponses.from(exception)
```

app layer는 `StandardResponse`를 알지 않는다. app layer는 `CreateMemeEmojiDraftResponse`, `GetMemeEmojiResponse`, `PageResult<GetMemeEmojiSummaryResponse>` 같은 usecase response/result만 반환한다.

---

## Comment / Message Rules

코드 주석은 짧은 한글 단계형 주석을 사용한다.

```java
// 1) 사용자 검증
// 2) meme / emoji snapshot 조회
// 3) 상태 전이 가능 여부 확인
// 4) 저장 command 생성
// 5) 응답 변환
```

구분선 주석은 사용하지 않는다.

```text
Avoid:
// ========================================
// Patch Meme Emoji
// ========================================
```

사용자에게 노출되는 exception message는 한글을 우선한다. 에러 코드는 의미가 명확해야 하며 message와 일치해야 한다.

---

## Build / Verification

수정 범위에 따라 가능한 가장 좁은 compile을 먼저 실행한다.

```powershell
./gradlew.bat :meme-emoji:domain:meme-emoji-domain:compileJava
./gradlew.bat :meme-emoji:port:meme-emoji-port:compileJava
./gradlew.bat :meme-emoji:api:meme-emoji-api:compileJava
./gradlew.bat :meme-emoji:app:meme-emoji-app:compileJava
./gradlew.bat :meme-emoji:infra:meme-emoji-infra:compileJava
./gradlew.bat :meme-emoji:wiring:meme-emoji-wiring:compileJava
./gradlew.bat :meme-emoji:adapters:lambda:compileJava
```

여러 계층을 함께 수정했다면 다음 순서를 우선한다.

```text
domain -> port -> api -> app -> infra -> wiring -> adapters
```

---

## Preferred Work Process

`meme-emoji` 작업 시 다음 순서로 확인한다.

```text
1. 관련 Handler와 route path 확인
2. MemeEmojiRequestDto와 MemeEmojiApiConverter 확인
3. port usecase request/response 계약 확인
4. ApplicationService와 policy 확인
5. 외부 BC port 계약 확인
6. repository/service 변경 필요 여부 확인
7. wiring 추가 필요 여부 확인
8. 최소 변경으로 구현
9. 관련 compile 실행
10. 변경 요약과 남은 리스크 보고
```

프론트엔드 연동 이슈를 볼 때는 back 계약을 먼저 확인하고, 불일치는 다음 형식으로 보고한다.

```text
Mismatch:
- API:
- Back expects:
- Front currently sends:
- Recommended fix:
- Back change needed:
```

---

## Do Not

```text
- Handler에서 domain/infra 구현체를 직접 참조하지 않는다.
- app layer에서 StandardResponse를 사용하지 않는다.
- QueryRepository에서 update/delete를 처리하지 않는다.
- AtomicRepository에서 단순 조회를 담당하지 않는다.
- full table scan을 새로 만들지 않는다.
- 전달 객체에 setter를 만들지 않는다.
- route path에 {memeEmojiId}를 새로 만들지 않는다. 단건은 {id}를 쓴다.
- MemeEmojiApiConverter를 우회해 path/body/session 값을 app layer에 흩뿌리지 않는다.
- 다른 BC entity 전체를 직접 의존하지 않는다.
- MemeEmoji 비즈니스 규칙을 request/command 안에 길게 숨겨두지 않는다.
- #===== 또는 긴 구분선 주석을 사용하지 않는다.
```

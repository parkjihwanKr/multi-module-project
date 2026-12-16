# Back AGENTS.md

## Project Overview

이 디렉토리는 `multi-module-project`의 백엔드 영역이다.

```text
/multi-module-project
  └─ AGENTS.md
```

`/multi-module-project` 사용 기술
- Java 17
- Gradle
- AWS Lambda
- API Gateway HTTP API v2
- DynamoDB
- SQS
- S3

AWS Infra 기반의 서버리스 백엔드 프로젝트이다.

---

## Language & Build

- Java 17을 사용한다.
- Gradle 기반 멀티 모듈 구조를 사용한다.
- AWS SDK v2를 사용한다.
- Lambda adapters 모듈은 fatJar 또는 shadowJar 형태로 배포한다.
- `api`, `wiring` 모듈은 보통 adapters에 포함되어 배포되며 별도 라이브러리 publish 대상으로 보지 않는다.
- `domain`, `port`, `app`, `infra`는 재사용 가능한 라이브러리 성격으로 관리할 수 있다.

---

## Module Responsibility

일반적인 도메인 모듈 구조는 다음과 같다.

```text
domain
  - Entity
  - Enum
  - Domain policy
  - Domain-specific assert

contract
  - DomainResponse
  - DomainRequest

port
  - InboundPort
  - OutboundPort
  - Query / Command / Result 계약

app
  - ApplicationService
  - Policy orchestration
  - 도메인 흐름 조립
  - 외부 BC port 조합

infra
  - Repository 구현체
  - AWS DynamoDB / SQS / S3 구현
  - 외부 시스템 adapter

api
  - Request DTO
  - Response DTO
  - API converter

adapters/lambda
  - Lambda Handler
  - API Gateway request parsing
  - StandardResponse 반환

wiring
  - DI 구성
  - Service / Repository / Client 조립
```

---

## Module Dependency Rules

모듈 간 의존 방향은 다음을 따른다.

```text
adapters → api, contract, wiring
api → contract
app → contract, port | export, domain, external BC port
infra → contract, port, domain, platform/common infrastructure
export-infra → contract, export, domain, platform/common infrastructure
wiring → app, infra, contract, port, auth-port, external BC port
contract → common only | domain
port → contract, domain, common
export → contract, domain, common
domain → common only
```

의존 금지 룰은 다음을 따른다.

```text
domain   → app / port / infra / api / adapters
app      → infra implementation, excluded from external BC export
api      → infra
adapters → infra 직접 의존
adapters → domain 직접 의존
infra    → adapters
infra    → api
```

---

## Layer Communication Rules

### clients → adapters

clients는 백엔드 API에 JSON 요청을 보내고, adapters는 이를 각 도메인의 `api` 모듈에 정의된 Request DTO 계약에 맞게 파싱한다.

```text
client JSON 요청 → Handler
Request DTO로 파싱 / 변환

Handler 응답 → client
StandardResponse 형태의 JSON 응답 수신
```

예시:

```java
EmojiRequestDto.CreateOneDto
StandardResponse<PromotionResponseDto>
```
## RequestDto Rules

요청 DTO는 외부 API 입력 계층이므로, 클라이언트에서 전달되는 값은 가능한 한 **문자열 기반의 원시 입력 값**으로 받는다.

요청 DTO(`*RequestDto` 및 그 안의 중첩 DTO)는 class로 통일하고, 인스턴스 필드는 `private final`로 선언해 생성 이후 재할당을 금지한다. 요청 DTO에 record는 사용하지 않는다.

JSON 역직렬화는 생성자 또는 `@Builder` + `@Jacksonized`로 생성 시 값을 전달하며, final 필드 주입을 위한 `@NoArgsConstructor(force = true)`는 사용하지 않는다. 기존 JSON 필드명·별칭·기본값·검증 조건은 유지한다. `final`은 참조 재할당을 제한하며 컬렉션 내부까지 불변으로 만들거나 입력의 진위를 보장하지는 않는다.

도메인 타입으로의 변환은 `ApiConverter` 또는 별도 Mapper 계층에서 수행한다.

---

## 1. 기본 변환 규칙

필드는 다음과 같이 변환해서 받는다.

| Java 내부 타입          | RequestDto 타입     | 요청 예시                    |
| ------------------- | ----------------- | ------------------------ |
| `BigDecimal`        | `String`          | `"12000.50"`             |
| `Instant`           | `String`          | `"2026-06-12T00:00:00Z"` |
| `Enum`              | `String`          | `"REVIEW_PENDING"`       |
| `Boolean`           | `Boolean`         | `true`                   |
| `Long`              | `Long`            | `10000`                  |
| `Integer`           | `Integer`         | `20`                     |
| `List<Enum>`        | `List<String>`    | `["CUTE", "FUNNY"]`      |
| `List<ValueObject>` | `List<NestedDto>` | `[{ "fileKey": "..." }]` |
| `ID`                | `String`          | `"prd-001"`              |

```text
BigDecimal  →   String
Instant     →   String
Enum        →   String
```

---

## 2. BigDecimal

금액, 가격, 할인율 등 정밀도가 중요한 숫자 값은 `BigDecimal`로 직접 받지 않고 `String`으로 받는다.

```java
private String price;
private String discountRate;
```

요청 예시:

```json
{
  "price": "12000",
  "discountRate": "10.5"
}
```

검증 예시:

```java
@Pattern(
    regexp = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$",
    message = "가격은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다."
)
private String price;
```

변환은 Converter에서 수행한다.

```java
BigDecimal price = new BigDecimal(dto.getPrice());
```

---

## 3. Instant

날짜/시간 값은 `Instant`로 직접 받지 않고 `String`으로 받는다.

요청 표준 형식은 **ISO-8601 Instant 문자열**을 사용한다.

```text
yyyy-MM-dd'T'HH:mm:ss'Z'
```

요청 예시:

```json
{
  "saleStartAt": "2026-06-12T00:00:00Z",
  "saleEndAt": "2026-06-30T23:59:59Z"
}
```

DTO 예시:

```java
@NotBlank(message = "판매 시작일은 필수입니다.")
@Pattern(
    regexp = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z$",
    message = "판매 시작일은 yyyy-MM-dd'T'HH:mm:ss'Z' 형식이어야 합니다."
)
private String saleStartAt;

@NotBlank(message = "판매 종료일은 필수입니다.")
@Pattern(
    regexp = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z$",
    message = "판매 종료일은 yyyy-MM-dd'T'HH:mm:ss'Z' 형식이어야 합니다."
)
private String saleEndAt;
```

변환은 Converter에서 수행한다.

```java
Instant saleStartAt = Instant.parse(dto.getSaleStartAt());
Instant saleEndAt = Instant.parse(dto.getSaleEndAt());
```

판매 기간 검증은 Converter 또는 Application Request 객체 생성 시 수행한다.

```java
if (!saleEndAt.isAfter(saleStartAt)) {
  throw new CustomException(...);
}
```

---

## 4. Enum

Enum 값은 요청 DTO에서 Enum 타입으로 직접 받지 않고 `String`으로 받는다.

```java
private String category;
private String status;
private String sort;
```

요청 예시:

```json
{
  "category": "CLOTHES",
  "status": "REVIEW_PENDING",
  "sort": "LATEST"
}
```

변환은 Converter에서 수행한다.

```java
ProductCategory category = ProductCategory.fromCode(dto.getCategory());
ProductStatus status = ProductStatus.fromCode(dto.getStatus());
```

Enum 변환 실패 시에는 도메인 또는 API 전용 ExceptionCode를 사용한다.

```java
throw new ProductCustomException(ProductExceptionCode.INVALID_CATEGORY);
```

---

## 5. Boolean

Boolean 값은 요청 DTO에서 `Boolean` 래퍼 타입으로 받는다.

`boolean` 원시 타입은 사용하지 않는다.

```java
private Boolean searchable;
private Boolean isPrimary;
private Boolean isDerivative;
```

이유는 다음과 같다.

```text
boolean  → 값이 없으면 false로 기본 처리됨
Boolean  → null을 통해 "요청하지 않음"과 "false 요청"을 구분 가능
```

요청 예시:

```json
{
  "searchable": true,
  "isPrimary": false,
  "isDerivative": true
}
```

생성 요청에서 필수라면 `@NotNull`을 사용한다.

```java
@NotNull(message = "검색 노출 여부는 필수입니다.")
private Boolean searchable;
```

수정 요청에서는 선택 값으로 둘 수 있다.

```java
private Boolean searchable;
```

---

## 6. List

List 값은 요청 DTO에서 `List<String>` 또는 중첩 DTO 리스트로 받는다.

태그처럼 단순 문자열 목록이면 `List<String>`을 사용한다.

```java
@Size(max = 3, message = "태그는 최대 3개까지 입력할 수 있습니다.")
private List<
    @NotBlank(message = "태그에는 빈 값을 입력할 수 없습니다.")
    @Size(max = 20, message = "각 태그는 20자 이하여야 합니다.")
        String> tags;
```

요청 예시:

```json
{
  "tags": ["CUTE", "FUNNY", "CAT"]
}
```

이미지 목록처럼 복합 객체라면 중첩 DTO 리스트를 사용한다.

```java
@Valid
@NotNull(message = "이미지 목록은 필수입니다.")
@Size(min = 1, max = 10, message = "이미지는 최소 1개, 최대 10개까지 등록할 수 있습니다.")
private List<ImageDto> images;
```

---

## 7. ID 필드

식별자 값은 `String`으로 받는다.

```java
private String id;
private String productId;
private String emojiId;
private String memeId;
private String orderId;
private String paymentKey;
```

필수 값이면 `@NotBlank`를 사용한다.

```java
@NotBlank(message = "상품 ID는 필수입니다.")
private String productId;
```

길이 제한이 필요한 외부 키는 `@Size`를 함께 사용한다.

```java
@NotBlank(message = "결제 키는 필수입니다.")
@Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
private String paymentKey;
```

---

## 8. Create 요청과 Patch 요청의 차이

생성 요청은 필요한 값을 명확히 받아야 하므로 필수 필드에 `@NotBlank`, `@NotNull`을 사용한다.

```java
@NotBlank(message = "이름은 필수입니다.")
private String name;

@NotNull(message = "검색 노출 여부는 필수입니다.")
private Boolean searchable;
```

수정 요청은 부분 수정이 가능하므로 대부분 선택 값으로 둔다.

```java
private String name;
private String description;
private Boolean searchable;
private String saleStartAt;
private String saleEndAt;
```

다만 Patch 요청은 아무 값도 없는 요청을 막기 위해 `@AssertTrue`로 최소 1개 수정 값 검증을 추가한다.

```java
@AssertTrue(message = "수정할 값을 하나 이상 입력해야 합니다.")
public boolean hasPatchValue() {
  return hasText(name)
      || hasText(description)
      || searchable != null
      || hasText(saleStartAt)
      || hasText(saleEndAt);
}
```

---

## 9. RequestDto에서 하지 않는 것

RequestDto는 HTTP 요청 값을 받는 계층이므로 아래 책임을 가지지 않는다.

```text
- 도메인 객체 생성
- DynamoDB AttributeValue 생성
- BigDecimal 연산
- Instant 기간 정책 판단
- Enum 비즈니스 전이 검증
- 소유자 권한 검증
```

이런 처리는 Converter, ApplicationService, Domain Request, Validator 계층에서 수행한다.

---

## 10. 최종 기준

RequestDto는 외부 입력을 안정적으로 받는 역할까지만 담당한다.

도메인 타입 변환과 비즈니스 검증은 아래 계층에서 처리한다.

| 책임                         | 처리 위치                                |
| -------------------------- | ------------------------------------ |
| 문자열 입력 수신                  | `RequestDto`                         |
| 기본 형식 검증                   | `RequestDto Validation`              |
| `String` → `BigDecimal` 변환 | `ApiConverter`                       |
| `String` → `Instant` 변환    | `ApiConverter`                       |
| `String` → `Enum` 변환       | `ApiConverter`                       |
| 기간 전후 검증                   | `Application Request` 또는 `Validator` |
| 권한 검증                      | `ApplicationService` 또는 `Validator`  |
| 상태 전이 검증                   | `Domain` 또는 `Validator`              |

## Request Naming Rules

권장 형식은 다음과 같다.

```text
동사 + 도메인 + Request
```

## Request/Response Rules

Request는 RequestDto 안의 필드를 :app 모듈(orchestraction layer)로 옮기는 역할이다.

Patch...Request안의 필드는 null을 부분적으로 허용 가능하다.

```text
PatchPromotionRequest
```

예외적으로 삼항의 의미를 나타내는 필드를 사용 할 때 또한 가능하다.

```text
Boolean searchable
```

| 요청 Body | 결과 |
|---|---|
| `{ "searchable": true }` | 검색 노출 상태로 변경 |
| `{ "searchable": false }` | 검색 비노출 상태로 변경 |
| `{}` | `searchable` 값은 변경하지 않음 |


### adapters → app

adapters layer에서 app layer로 전달할 때는 `api` 모듈의 Request DTO 또는 app 계층 입력 객체를 사용한다.
app layer는 client-facing 응답 포맷인 `StandardResponse`를 알지 않는다.

```text
Handler → ApplicationService
Request DTO 또는 변환된 입력 객체 전달

ApplicationService → Handler
도메인 Response DTO 또는 Result 반환
```

예시:

```java
EmojiApiConverter.toCreateEmojiRequest(request)
GetEmojiResponse
GetEmojiResult
```

### adapters → client response

Handler는 app layer의 반환값을 표준 응답 객체로 감싸 client에 반환한다.

```text
Success
ApiSuccessResponses.ok(response)

Failure
ApiErrorResponses.from(exception)
```

예시:

```java
ApiSuccessResponses.ok(GetEmojiResponse)
ApiErrorResponses.from(exception)
```

---

### 객체 선언 방식

같은 도메인에서 같은 도메인의 포트/계약 선언
```text
예시) PrepareOrderLineHandler
- PrepareOrderApplicationServiceImplV1 applicationService;

예시 2) PrepareOrderServiceImplV1
- PrepareOrderDdbAdapterV1 adapter;
```

앱 모듈에서 도메인 선언 방식
```text
예시) PrepareOrderApplicationServiceImplV1
- PrepareOrderServiceV1 service;
- Supplier<CommerceCatalogOutboundPortV1> commerceCatalogOutboundPortSupplier
- PromotionCommandOutboundPortV1 promotionCommandOutboundPort;
```

---

### app → 다른 BC와의 연결

ApplicationServiceImplV1 내부에서 다른 영역의 port를 주입 받을 수 있다.

단, 순환 참조 이슈로 인한 ...OutboundPort의 이름을 가진 Port를 제외하고는 다른 Port를 주입 받을 수 없다.

DO NOT : ProductApplicationServiceImplV1 → OrderApplicationServiceV1

DO NOT : app 모듈을 제외한 다른 책임의 모듈 또는 인프라를 가지는 것을 금지한다. 

### app → infra / service

ApplicationServiceImplV1에서 infra ServiceImplV1 또는 repository로 이동할 때는 상황에 따라 Request, Query, Command, TxnCommand를 사용한다.

```text
- adapters에서 받은 Request를 app → infra service로 그대로 전달할 수 있다.
- repository로 전달할 때는 Query / Command / TxnCommand를 우선 사용한다.
- 전체 엔티티 저장 계열은 Domain 객체를 직접 넘겨도 된다.
```

---

### service → repository

service와 repository 사이 요청 객체는 다음 규칙을 따른다.

```text
Simple Get / List        → Query
Create / Update / Delete → Command
Atomic Update            → Command
TransactWrite            → TxnCommand
Projection Response      → Result
Pure Response            → Domain
```

---

## Query / Command / Result Naming Rules

권장 형식은 다음과 같다.

```text
동사 + 도메인 + Query
동사 + 도메인 + Command
동사 + 도메인 + TxnCommand
동사 + 도메인 + Result
```

요청 예시:

```java
CreateSessionQuery
GetSessionQuery
PatchSessionQuery
DeleteSessionQuery
RefreshSessionQuery
UpsertSessionCommand
CreateOrderTxnCommand
GetEmojiResult
PatchEmojiResponse
```

응답 예시:

```java
GetEmojiSummaryResult
Emoji
```

`Find`보다는 `Get`을 우선 사용한다.

```java
// Prefer
GetEmojiQuery

// Avoid
FindEmojiQuery
```

---

## Query / Command / Result Rules

RequestDto, ...Request에서 값을 정제해서 가지고 와, 실제 DynamoDB의 table에 넣는 값이다.

Query/Command/Result에 해당하는 객체/필드는 null 일 수 없다.


## Infra DDB Adapter / Service Naming Rules

### 도메인 경계·조립·인프라 책임 규칙

다음 규칙은 기존 예시 및 전체 엔티티 전달 허용 규칙보다 우선한다.

1. `:app`은 외부 BC의 `...OutboundPort`를 통해 도메인 간 흐름을 조율한다. Order DDB adapter가 독립 BC인 Product/BurstProduct 또는 Inventory 테이블을 직접 조회·수정하거나 해당 BC의 필드·조건식을 소유해서는 안 된다. Order에 종속된 Reservation 테이블은 Order 저장 경계에 포함할 수 있다.
2. 여러 BC의 변경에 원자성이 필요하면 각 BC의 infra가 자기 변경 계획을 만들고, app이 외부 포트를 통해 이를 모아 전달한다. app에 AWS SDK 타입·테이블명·DynamoDB 표현식을 노출하지 않는다. 책임 분리를 이유로 기존 원자성·멱등성·조건부 재고 보호를 없애지 않는다.
3. app은 검증된 `...Command`/`...TxnCommand`를 infra service에 전달한다. 신규 주문을 `Order.builder()`나 `OrderFactory`로 app에서 조립하지 않는다. 도메인 조립·Factory 호출은 Command를 받은 infra service/mapper가 수행한다. app이 도메인 타입을 아는 것과 도메인 조립을 담당하는 것은 다르다.
4. 타입을 한 번만 사용하더라도 `import`를 사용하고 본문에서 패키지 전체 경로를 반복하지 않는다. 실제 단순 이름 충돌이 있을 때만 필요한 타입에 한해 예외를 허용한다.
5. 신규 ApplicationService는 기존/legacy ApplicationService를 DI하거나 `Supplier<ApplicationService>`로 감싸 호출하지 않는다. 특히 Burst EmojiItem 흐름은 legacy `PrepareOrderApplicationServiceV1#prepareLine`을 호출하지 않는다. 중복이 생겨도 자신의 app 내부에서 조회·정책·Command 생성 흐름을 처리하고 자신의 service port를 호출한다. 순수 정책/helper의 재사용은 허용한다.
6. DDB와 SQS처럼 저장소/전송 책임이 다르면 `...DdbAdapterV1`, `...SqsAdapterV1`로 나눈다. 같은 BC 안에서 접수→발행→결과 기록 및 실패 복구를 조율하는 책임은 infra `...ServiceImplV1`에 둔다. 다른 BC를 조율하는 책임은 app에 둔다.
7. 최하위 adapter는 AWS client, table/queue 설정, validator 등 직접 IO에 필요한 의존성만 받는다. Clock·직렬화기 등 직접 IO에 필요한 값/유틸리티는 허용하되, 다른 service나 다른 adapter를 주입받아 연쇄적으로 호출하지 않는다. `QueueAdapter → RetryServiceImpl → RetryTaskAdapter` 형태를 만들지 않는다.
8. retry task와 queue receipt의 저장·조회·조건부 변경은 각각의 leaf adapter가 맡고, 재시도 순서·lease·발행 복구의 조율은 service가 leaf adapter들을 직접 조합한다. wiring에서 동일 AWS client를 공유한다. 동일 client를 여러 leaf adapter에 전달하는 것 자체를 중복 연결이나 자원 낭비로 판단하지 않는다.
9. 테스트 및 테스트 helper/fixture는 해당 모듈의 `src/test/java` 아래에서 관리한다. 별도 fixture 모듈이나 `testFixtures` 소스셋을 만들지 않는다.
10. 재구성 시 기존 app/wiring 모듈을 우선 활용한다. 단순 코드 이동을 위해 Gradle 모듈을 늘리지 않는다. 새 모듈이 실제로 필요하면 추가 목적과 기존 모듈로 처리하기 어려운 이유를 먼저 설명한다.

### 행동별 app 정책 소유 규칙

- 정책은 해당 행동을 수행하는 `:app` 모듈 안에 둔다. 정책 공유만을 위한 `order-prepare-policy-app` 같은 별도 Gradle 모듈을 만들지 않는다.
- 일반 주문 준비, Burst 상품 주문 준비, Burst 이모지 주문 준비, 삭제 등은 각자의 정책을 소유한다. 주문 준비의 판매 중 검증을 삭제 정책으로 전파하지 않는다.
- 동일한 계산·멱등성 규칙이 있어도 행동별 변경 이유가 다르면 정책을 분리한다. 공통 데이터 계약이나 순수 유틸리티의 재사용과 업무 정책의 공통화를 구분한다.

### Order DynamoDB 요청 구성 규칙

- `:order`에서 `DynamoDbClient`를 주입받아 실제 요청을 실행하는 모든 DDB adapter에 적용한다. 이름이 아직 `Repository`/`Adapter`이거나 내부 클래스로 구현된 경우에도 동일하다. 클라이언트 검증만 하는 support와 wiring은 요청 실행 adapter로 보지 않는다.
- 기존 `OrderDdbSchema`, `OrderDdbTokens`, `OrderDdbExpressions` 및 Outbox 전용 상수를 먼저 확인하고 재사용한다. 새로운 필드·인덱스·토큰·표현식도 해당 상수 파일에 선언한다. 요청 코드에 컬럼명, `#name`/`:value` placeholder, 조건식·갱신식·조회식을 문자열로 반복하지 않는다.
- 각 adapter에는 그 책임에 대응하는 `...DdbRequestMapper` 클래스를 반드시 둔다. mapper는 SDK 요청·트랜잭션 항목·키·attribute name/value map의 구성을 담당한다. builder를 단순히 다른 이름으로 감싸는 데 그치지 않고 요청 조립을 옮긴다.
- adapter는 validator 호출, AWS IO 실행, 응답 전달 및 예외/멱등 충돌 처리가 드러나도록 유지한다. mapper에 client, 다른 adapter/service, IO, 업무 정책을 넣지 않는다.
- mapper는 stateless static 함수로 구성하며 필요한 table·Command·Query·시간·값을 인자로 받는다. 기존 mapper가 있으면 확장하거나 명칭을 정리하고 같은 책임의 mapper를 중복 생성하지 않는다.
- 기준 예시는 `:product:infra:product-crud-infra`의 `ProductCrudRepositoryV1`와 `ProductCrudRequestMapper`이다. 참고를 위해 Product 코드를 읽는 것과 해당 Product 클래스의 이름/동작을 변경하는 것은 별개이며, Order 작업 중 Product의 예정된 rename을 임의 수행하지 않는다.

아래 규칙은 기존 Repository 명명 예시보다 우선 적용한다.

1. `DomainRepositoryV1`, `DomainRepositoryImplV1`는 `DomainDdbAdapterV1`으로 명명한다.
2. 책임에 따라 `DomainQueryDdbAdapterV1`, `DomainCommandDdbAdapterV1`, `DomainTxnDdbAdapterV1`으로 구분할 수 있다.
3. DDB Adapter는 별도의 Repository/Adapter 인터페이스를 구현하지 않는다. 런타임에서는 infra의 `Domain...ServiceImplV1` 내부에서만 구현체를 직접 DI하여 사용한다. wiring의 생성·조립과 테스트의 직접 검증은 허용한다.
4. `DomainServiceImplV1`는 `:port` 모듈에 정의된 `DomainServiceV1` 인터페이스를 구현할 수 있다. app은 이 Service 인터페이스에 의존하고 DDB Adapter 구현체를 알지 않는다.
5. Service에도 Query/Command/Txn 수식어를 사용할 수 있다. 예: `ProductCommandServiceV1`, `ProductCommandServiceImplV1`.
6. DDB Adapter는 low-level `DynamoDbClient`를 사용한다. 조회 Adapter는 조회만 담당하며 full table scan을 사용하지 않는다. 명령 Adapter의 단순 조회 및 도메인 orchestration은 Service/app으로 분리한다.

## Repository Rules

Repository는 책임에 따라 분리한다.

### QueryRepository

조회성 Repository이다.

```text
- low-level DynamoDbClient 사용을 한다.
- 단순 get / list / query / page 조회를 담당한다.
- 복잡한 UpdateExpression은 담당하지 않는다.
- 단, 도메인 책임이 작으면 단순히 `DomainRepository`로 통합해도 된다.
```

예시:

```java
EmojiQueryRepository
ProductQueryRepository
ReactionQueryRepository
```

---

### AtomicRepository

조건부 업데이트, 카운터 증가, 상태 전이, 부분 필드 수정처럼 원자성이 필요한 처리를 담당한다.

```text
- low-level DynamoDbClient 사용을 한다.
- UpdateExpression, ConditionExpression을 직접 제어한다.
- ReturnValues, ReturnValuesOnConditionCheckFailure를 활용할 수 있다.
```

예시:

```java
EmojiAtomicRepository
InventoryAtomicRepository
ReactionAtomicRepository
PromotionAtomicRepository
```

---

### TxnRepository

TransactWriteItems가 필요한 멀티 아이템 트랜잭션 처리를 담당한다.

```text
- low-level DynamoDbClient 사용을 선호한다.
- 여러 도메인의 상태를 한 번에 변경해야 하는 경우 사용한다.
```

예시:

```java
OrderTxnRepository
PaymentTxnRepository
InventoryReservationTxnRepository
```

요청 객체

```text
[Domain] + [Txn] + [Command]
```

응답 객체

```text
[Domain]
[Domain] + [Txn] + [Result]
```

응답 객체는 Domain의 반환보다, DomainTxnResult 형태를 선호한다.

단, 데이터의 정합성이 깨질 수 있다는 tradeOff가 발생할 수 있는 점을 주의 할 것

eg.. id : partitionKey + sortKey의 조합

---

## OutboundPort Rules

OutboundPort는 책임에 따라 나눈다.

조회성 포트는 다음처럼 작성한다.

```java
EmojiQueryOutboundPort
ProductQueryOutboundPort
SessionQueryOutboundPort
```

명령성 포트는 트랜잭션 또는 명령성 처리가 명확할 때만 둔다.

```java
OrderCommandOutboundPortV1
PaymentCommandOutboundPortV1
```

도메인 책임이 작고 Query / Command 분리가 과하면 단일 포트로 처리할 수 있다.

```java
NotificationOutboundPort
```

---

## DynamoDB Client Rules

### DynamoDbClient low-level 사용

다음 경우에 사용한다.

```text
- 간단한 CRUD 직접 구성
- Projection 객체가 필요한 구성
- PageResult 반환이 필요한 구성
- UpdateExpression 직접 구성
- ConditionExpression 직접 구성
- Atomic counter 증가 / 감소
- 특정 attribute만 projection
- TransactWriteItems
- ReturnValuesOnConditionCheckFailure
- 복잡한 상태 전이 처리
```

---

## Request / Query / Command Validation Rules

### 제목·이름·설명 입력 정책

- `product`, `commerce-catalog`, `promotion`, `emoji`, `meme-emoji`, `meme`의 생성·수정 입력은 `common:contract`의 `ContentTextAssert`를 사용한다. API뿐 아니라 export Command와 비동기 catalog 소비 경로에도 적용한다.
- 문자·결합 문자·십진 숫자·일반 공백과 특수문자 `(`, `)`, `,`, `[`, `]`, `-`, `_`, `/`를 제목·이름에 허용한다. 설명에는 마침표 `.`, 느낌표 `!`, LF/CRLF 줄바꿈, `%`, `°`, `℃`, `℉`를 추가 허용한다. 역슬래시, 탭, 제어·제로폭 문자, 이모지, 따옴표, 꺾쇠 등 목록 밖 문자는 허용하지 않는다.
- 잘못된 문자를 자동 삭제·치환하지 않고 400 입력 오류로 거부한다. 선택 필드의 null/필수 여부와 기존 길이 제한은 각 Request/Command의 기존 검증을 유지한다.
- 공통 검증 객체는 `final` + private 생성자 + 정적 검증 메서드로 구현한다. 필드명 인자를 먼저 받으며, Request/Command 생성자에서 호출한다. 전달 객체는 private final 필드, 생성자 검증, `of`/Builder와 getter를 사용하고 setter를 추가하지 않는다.
- 욕설은 `ProfanityFilter`의 공통 사전 `common/utils/src/main/resources/content/profanity-tokens.txt`와 기존 NFKC·공백/기호 무시·반복/리트스피크 정규화로 검사한다. 원문을 보존하며 검사용 정규화 결과를 저장하지 않는다.
- 프론트 사전은 `prod-frontend/scripts/sync-content-policy.mjs`로 동기화하며, 사전과 Java/TypeScript 검증의 공통 테스트 사례를 함께 갱신한다. 새 금칙어는 정상 단어의 부분 일치 오탐을 검토한 뒤 추가한다.
- 업로드를 수반하는 상품·이모지 초안은 presign 워크플로우 입력에서도 먼저 검증하고, 실제 도메인 생성 때 재검증한다.
- 이 정책은 입력·검색 품질 제한이며 SQL Injection/XSS 방어 전체를 대체하지 않는다. 출력은 일반 텍스트로 인코딩하고, 사용자 입력을 SQL/HTML/스크립트 문자열에 직접 조립하지 않는다.

Request, Query, Command 생성자에서는 기본 검증을 수행한다.

공통 검증은 `ValidationAssert`를 사용한다.

도메인 특화 검증은 각 도메인별 Assert 클래스를 사용한다.

```text
ValidationAssert
  - null 검증
  - blank 검증
  - positive 검증
  - range 검증
  - collection empty 검증

PaymentAssert
  - provider 검증
  - currency 검증
  - paymentKey 검증

ProductAssert
  - 판매 기간 검증
  - 상품 상태 검증

OrderAssert
  - 주문 상태 전이 검증

UseCaseSupport
  - Instants → String 변환
```

`ValidationAssert` 사용 시 인자 순서는 다음을 따른다.

```java
ValidationAssert.requireNonBlank("fieldName", value);
ValidationAssert.requireNonNull("fieldName", value);
ValidationAssert.requirePositive("fieldName", value);
```

즉, `fieldName`을 먼저 쓰고, 실제 값을 두 번째로 둔다.

---

## Request / Query / Command Object Style

전달 객체는 다음 스타일을 선호한다.

```text
- private final 필드 필수 사용
- 생성자에서 검증
- static of(...) 제공
- static from(...) 제공
- 필요하면 Builder 제공
- getter 제공
- setter 사용 금지
```

예시:

```java
public final class GetEmojiQuery {

  private final String id;

  private GetEmojiQuery(String id) {
    ValidationAssert.requireNonBlank("id", id);
    this.id = id;
  }

  public static GetEmojiQuery of(String id) {
    return new GetEmojiQuery(id);
  }

  public String getId() {
    return id;
  }
}
```

---

## API Route Path Rules

Route Path는 다음 규칙을 따른다.

기본 형식은 다음과 같다.

```text
/v1/my-domains
```

도메인은 기본적으로 복수형을 사용한다.

```text
/v1/emojis
/v1/products
/v1/orders
/v1/reactions
/v1/comments
```

복수형이 부자연스러운 경우에만 단수형을 허용한다.

```text
/v1/reservation
```

단건 리소스는 `{id}`를 사용한다.

```text
GET /v1/emojis/{id}
PATCH /v1/emojis/{id}
DELETE /v1/emojis/{id}
```

`{emojiId}`처럼 도메인명을 반복하지 않는다.

행위성 API가 필요하면 `{id}` 뒤에 동사형 하위 경로를 붙인다.

```text
PATCH /v1/emojis/{id}/approve
PATCH /v1/emojis/{id}/reject
PATCH /v1/emojis/{id}/restore
PATCH /v1/emojis/{id}/soft-delete
```

`approved`가 아니라 `approve`처럼 동사형을 사용한다.

중첩 리소스는 명확한 소유 관계가 있을 때만 사용한다.

```text
PATCH /v1/emojis/{id}/images/{emojiImageId}
GET /v1/posts/{id}/comments
GET /v1/comments/{id}/reactions
```

단, 다른 BC의 책임을 과하게 침범하면 `/v1/reactions` 같은 독립 route를 우선 검토한다.

---

## Lambda Function Naming Rules

Lambda Function Name은 다음 형식을 사용한다.

```text
동사-도메인-adapters
```

도메인은 route와 마찬가지로 복수형을 우선 사용한다.

예시:

```text
create-emoji-adapters
get-emoji-adapters
patch-emoji-adapters
approve-emoji-adapters
restore-emoji-adapters
soft-delete-emoji-adapters
get-summarized-emojis-adapters
health-check-emoji-adapters
```

복합 동사가 필요하면 의미를 유지한다.

```text
get-posts-summary-adapters
patch-emoji-image-adapters
```

---

## Handler Naming Rules

Handler는 다음 형식을 사용한다.

```text
동사 + 도메인 + Handler
```

예시:

```java
CreateEmojiHandler
GetEmojiHandler
PatchEmojiHandler
ApproveEmojiHandler
RejectEmojiHandler
RestoreEmojiHandler
SoftDeleteEmojiHandler
PatchEmojiImageHandler
GetSummarizedPostPageHandler
```

---

## ApplicationService Naming Rules

ApplicationService는 다음 형식을 우선 사용한다.

```text
행위 + 도메인 + ApplicationService
행위 + 도메인 + ApplicationServiceImplV1
```

또는 단일 유스케이스가 명확하면 다음도 허용한다.

```text
CreateEmojiApplicationService
CreateEmojiApplicationServiceImplV1
```

정리성 / 스케줄러성 작업은 다음 형식을 허용한다.

```java
PromotionCleanupApplicationServiceV1
PromotionCleanupApplicationServiceImplV1
```

---

## Comment Style Rules

코드 주석은 짧은 단계형 주석을 선호한다.

선호 스타일은 다음과 같다.



```java
@Override
public void softDeleteOfRestore(DeleteProductRequest request) {
  // 1) 시간 측정
  Instant now = Instant.now(clock);

  // 2) 사용자 신원 조회
  UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

  // 3) 상품 조회
  Product product = queryService.getById(request.getId());

  // 4) 삭제 정책 검증
  policies.validateDelete(request, now, user, product);

  // 5) 플래그에 따른 소프트 딜리트/재생 로직
  if (request.isFlags()) {
    String catalogOutboxId = generateId();
    String catalogPayloadJson = payloadJson(product, ProductStatus.DELETED);
    SoftDeleteRestoreProductTxnCommand command =
            SoftDeleteRestoreProductTxnCommand.softDelete(
                    product.getId(),
                    user.getSub(),
                    product.getStatus(),
                    product.getVer(),
                    now,
                    catalogOutboxId,
                    catalogPayloadJson);
    commandService.softDelete(command);
  } else {
    String catalogOutboxId = generateId();
    String catalogPayloadJson = payloadJson(product, product.getPreviousStatus());
    SoftDeleteRestoreProductTxnCommand command =
            SoftDeleteRestoreProductTxnCommand.restore(
                    product.getId(),
                    user.getSub(),
                    product.getStatus(),
                    product.getPreviousStatus(),
                    product.getVer(),
                    now,
                    catalogOutboxId,
                    catalogPayloadJson);
    commandService.restore(command);
  }
}

```

피해야 할 스타일은 다음과 같다.

```java
// ========================================
// Validate User
// ========================================
```

`#=====` 같은 구분선 주석은 사용하지 않는다.

영어 주석보다 한글 주석을 선호한다.

단, 클래스명, 메서드명, 필드명은 영어를 사용한다.

---

## Error Message Rules

사용자에게 노출되는 exception message는 한글을 우선 사용한다.

예시:

```java
CREATE_POST_ACCESS_FORBIDDEN("게시글에 접근할 권한이 없습니다.")
```

에러 코드는 의미가 명확해야 하며, message는 코드 의미와 일치해야 한다.

---

## QueryString Request Rules

GET / DELETE API 또는 QueryStringParameter 기반 API에서는 RequestDto를 사용하지 않는다.

대신 Handler에서 QueryString을 직접 파싱하거나, api 모듈의 QueryParamConverter / ApiConverter를 통해 app 계층 Request로 변환한다.

QueryString 값은 모두 String으로 들어오므로 Instant, Enum, BigDecimal, LocalDateTime, ZonedDateTime은 직접 받지 않는다.

QueryString에서 받은 String 값은 Converter에서 다음 타입으로 변환한다.

- Enum: String → Enum
- BigDecimal: String → BigDecimal
- Instant / LocalDateTime / ZonedDateTime: String → 시간 타입
- Page 값: String → int / Integer

QueryString 검증은 다음 중 하나를 사용한다.

1. Handler에서 명시 검증
2. QueryParamConverter에서 명시 검증
3. app 계층 Request 생성자에서 ValidationAssert / DomainAssert로 최종 검증

검색 API 예시:

GET /v1/products/search?title=dddd&minPrice=1000&maxPrice=30000

Handler:
- queryParams 추출
- ProductApiConverter.toSearchRequest(queryParams) 호출
- ApplicationService 호출
- StandardResponse 반환

RequestDto:
- 사용하지 않음
## Standard Response Rules

Handler 응답은 `StandardResponse` 형태로 감싼다.

성공 응답과 실패 응답은 공통 응답 유틸을 사용한다.

예시:

```java
ApiSuccessResponses.ok(response)
ApiErrorResponses.from(exception)
```

Page 조회는 다음 형태를 허용한다.

```java
PageResult<GetMemeListResponse>
PageResult<GetPostSummaryResponse>
```

### Response DTO Serialization Rules

`StandardResponse<T>` 안의 `T`는 client-facing Response 객체이므로, JSON 직렬화 결과가 명확한 타입만 노출한다.

- `Instant`, `LocalDateTime`, `ZonedDateTime` 등 시간 타입은 Response 객체에서 `String`으로 변환한다.
  - `:common:utils` 모듈의 `UseCaseSupport`를 이용하여 `String`으로 변환한다.
  - `Instant`는 `UseCaseSupport#isoInstant`를 사용한다.
  - 권장 형식은 ISO-8601 문자열이다.
  - 예: `createdAt: "2026-05-27T12:34:56Z"`

- `BigDecimal`은 프론트 사용 목적에 따라 변환한다.
  - KRW 금액처럼 정수 단위가 보장되는 값은 `long` 또는 `int` amount로 변환한다.
    - 예: `priceAmount: 12900`
  - 소수 정밀도가 중요한 값은 `String`으로 변환한다.
    - 예: `discountRate: "0.125"`, `exchangeRate: "1391.45"`
  - client-facing Response에서 `BigDecimal`을 그대로 노출하지 않는다.

- `Enum` 형태는 Response 객체에서 `String`으로 변환하여 응답한다.

- Response 객체는 domain/entity를 그대로 노출하지 않고, 필요한 필드만 명시적으로 구성한다.

---

## Page Handler Rules

Page 조회 Handler는 다음 흐름을 따른다.

```text
1. ApiGwV2RequestAdapter로 query string 파싱
2. PageQueryParamNames 사용
3. PageRequest 생성
4. Domain Request로 변환
5. QueryService 호출
6. PageResult<Response> 반환
7. StandardResponse로 감싸기
```

---

## Clock Usage Rules

시간 생성과 비교는 `Clock`을 주입해서 처리한다.

```text
- app layer에서 정책 판단에 시간이 필요하면 Clock 주입 허용
- infra 내부에서 AWS timestamp 저장용으로만 필요하면 infra에서 처리
- updatedAt 기반 정책 판단은 app / policy에 두는 것을 우선 검토
- 단순 저장 시점 기록은 repository / infra에서 처리할 수 있다
```

---

## Policy Rules

복잡한 도메인 흐름은 ApplicationService에 직접 조건문을 과하게 넣지 말고 Policy로 분리한다.

예시:

```java
PrepareOrderPolicy
ConfirmPaymentPolicy
PromotionRegistrationPolicy
HardDeletePromotionPolicy
```

Policy는 다음 책임을 가진다.

```text
1. 입력 검증
2. 스냅샷 검증
3. 상태 전이 가능 여부 확인
4. Command 또는 Plan 생성
```

---

## Plan Object Rules

복잡한 유스케이스에서는 Plan 객체 사용을 허용한다.

예시:

```java
PrepareOrderPlan
CheckoutOrderPlan
CancelOrderPlan
ConfirmPaymentPlan
```

Plan은 ApplicationService가 여러 Command / TxnCommand를 만들기 전에 중간 의사결정 결과를 담는다.

---

## Domain Snapshot Rules

다른 BC의 Entity 전체를 직접 의존하지 말고 Snapshot을 사용할 수 있다.

예시:

```java
UserSnapshot
ProductSnapshot
OrderSnapshot
InventoryReservationSnapshot
```

Snapshot은 현재 유스케이스에 필요한 최소 필드만 가진다.

---

## Outbox Rules

비동기 처리는 Outbox 패턴을 사용한다.

기본 흐름은 다음과 같다.

```text
1. 동기 요청에서 도메인 상태와 outbox item 저장
2. DynamoDB Stream이 outbox item 감지
3. StreamHandler가 outbox를 SQS로 publish
4. SQS ConsumerHandler가 메시지 consume
5. ApplicationService가 후속 도메인 처리
6. outbox processed 처리
```

Outbox 예시:

```java
OrderOutbox
PaymentOutbox
NotificationOutbox
```

---

## Outbox Application / Processor Responsibility

infra ProcessorService는 AWS / SQS / DynamoDB stream 처리와 serialization 중심으로 둔다.

app ApplicationService는 도메인 orchestration을 담당한다.

예시:

```text
PaymentOutboxProcessorServiceImplV1
  - outbox 조회
  - SQS publish
  - 메시지 직렬화
  - infra 처리

PaymentOutboxConsumeApplicationServiceImplV1
  - consume orchestration
  - inventory release / consume
  - order status update
  - payment status update
```

infra가 다른 BC port를 직접 알게 되는 경우를 피함. 단, 서로의 영역이 유사 관계가 적절할 때는 사용

```text
Product <→ Inventory
Post    <→ Comment
```

---

## Transaction / Compensation Rules

Spring `@Transactional`이 없는 Lambda / serverless 구조에서는 다음을 고려한다.

```text
- 단일 DynamoDB 트랜잭션이면 TxnRepository에서 TransactWrite 사용
- 외부 API가 포함되면 Outbox 또는 보상 트랜잭션 사용
- try-catch만으로 모든 보상을 처리하려 하지 말고, 실패 후 재처리 가능한 상태를 남긴다
- 결제 / 재고 / 주문처럼 외부 시스템이 섞이면 idempotencyKey를 반드시 고려한다
```

---

## Idempotency Rules

결제, 주문, 재고 예약, 환불, outbox consume에는 idempotencyKey를 사용한다.

예시:

```text
CHECK_OUT#<uuid>
REFUND_SYNC#<uuid>
REFUND_ASYNC#<outboxId>
```

동일 요청 재시도 시 중복 차감 / 중복 환불 / 중복 상태 전이가 발생하지 않도록 한다.

---

## Inventory / Order / Payment Flow Rules

결제 확정 이후 일반적인 비동기 후속 처리 흐름은 다음과 같다.

```text
1. inventoryReservation status HELD → RELEASED or CONSUMED
2. inventory qty decrease
3. product status ON_SALE → SOLD_OUT if needed
4. order status PREPARE → PAID
5. payment status PENDING → SUCCEEDED
```

환불 / 거절 흐름에서는 다음을 고려한다.

```text
1. payment refund 요청
2. inventoryReservation release
3. order status REFUNDING → REFUNDED
4. payment status REFUNDED
5. outbox processed 처리
```

---

## S3 Key Strategy Rules

S3 key 생성은 Strategy 클래스로 분리한다.

예시:

```java
EmojiDraftImageKeyStrategy
ProductImageKeyStrategy
ProfileImageKeyStrategy
```

구체 Strategy 안에서는 path constant를 `private static final`로 둔다.

외부에는 필요한 key 생성 메서드만 public으로 노출한다.

---

## Private / Public Asset Rules

S3 asset은 private / public 성격을 구분한다.

```text
private asset
  - role_doc
  - product_certificate
  - emoji draft image
  - 승인 전 파일

public asset
  - product image
  - profile image
  - post asset
  - 승인 후 emoji image
```

public asset은 CloudFront + OAC 구성을 우선 고려한다.

---

## GitHub Actions Workflow Rules

workflow 파일은 반드시 다음 경로에 둔다.

```text
.github/workflows/*.yml
```

다음과 같은 하위 디렉토리 구조는 사용하지 않는다.

```text
.github/workflows/emojis/*.yml
```

GitHub Actions에서 `.github/workflows` 하위 디렉토리를 찾지 못하는 문제를 피하기 위함이다.

---

## GitHub Actions AWS OIDC Rules

AWS 배포는 GitHub OIDC 기반 assume role을 사용한다.

workflow에는 다음 권한이 필요하다.

```yaml
permissions:
  id-token: write
  contents: read
```

trust policy에는 다음 조건을 고려한다.

```text
aud = sts.amazonaws.com
sub = repo:<org>/<repo>:ref:refs/heads/<branch>
```

---

## CloudFormation Rules

CloudFormation 템플릿은 도메인별로 관리한다.

예시:

```text
infra/cfn/emoji/emoji.yml
infra/cfn/order/order.yml
infra/cfn/payment/payment.yml
infra/cfn/product/product.yml
```

배포 전에는 다음을 수행한다.

```text
1. deploy parameter 검증
2. ValidateTemplate
3. Deploy CloudFormation stack
4. 실패 시 DescribeStackEvents 출력
```

IAM 관련 리소스를 만들 때는 다음 capability를 사용한다.

```text
CAPABILITY_NAMED_IAM
```

---

## API Gateway / Lambda Permission Rules

API Gateway Lambda integration에는 alias 대상 permission을 명확히 둔다.

Route별 인증 여부를 구분한다.

```text
GET /health
  - AuthorizationType: NONE

일반 사용자 API
  - JWT authorizer 또는 session 인증 사용

공개 조회 API
  - 필요 시 AuthorizationType: NONE 허용
```

---

## Auth / Session Rules

인증은 Cognito Hosted UI와 자체 session cookie 흐름을 함께 고려한다.

주요 환경 변수 예시:

```text
COGNITO_DOMAIN
COGNITO_CLIENT_ID
COGNITO_CLIENT_SECRET
REDIRECT_URI
REDIRECT_AFTER_LOGIN
REDIRECT_AFTER_LOGOUT
COOKIE_DOMAIN
```

세션 쿠키 이름은 기본적으로 다음을 사용한다.

```text
sessionId
```

Swagger UI 테스트 시 다음 인증 방식을 고려한다.

```text
SessionCookie
  - apiKey
  - in: cookie
  - name: sessionId

BearerAuth
  - http bearer
```

---

## DTO Route Parameter Rules

Route path의 `{id}`와 body DTO의 필드는 Handler에서 하나의 Request로 합쳐 app layer에 전달한다.

예시:

```text
PATCH /v1/emojis/{id}/images/{emojiImageId}
```

Request DTO 예시:

```java
PatchEmojiImageRequest
  - id
  - emojiImageId
  - imageKey
  - altText
```

path parameter와 body를 따로 app layer에 넘기기보다 Request DTO로 합쳐 전달한다.

---

## DynamoDB Stream, Consumer Handler


## Reaction / Comment / Post Responsibility Rules

Reaction BC는 post / comment에 대한 reaction을 처리할 수 있다.

다만 Comment BC가 Reaction BC를 직접 강하게 아는 구조와 Reaction BC가 Comment BC를 강하게 아는 구조는 모두 신중히 검토한다.

권장 방향은 다음과 같다.

```text
Reaction은 독립 BC로 둔다.
Post / Comment는 reaction summary를 조회할 때 필요한 최소 계약만 사용한다.
상위 reaction 목록은 별도 API로 분리할 수 있다.
```

예시:

```text
GET /v1/posts/{id}
  - post 기본 정보
  - topReactions 일부 포함 가능

GET /v1/reactions?targetType=POST&targetId=...
  - reaction 상세 페이지 조회

GET /v1/comments/{id}/reactions
  - comment reaction 조회
```

---

## Frontend Integration Rules

프론트엔드 연동 시 back 확인 순서는 다음과 같다.

```text
1. Handler route path 확인
2. Request DTO 확인
3. Response DTO 확인
4. StandardResponse wrapper 확인
5. 인증 필요 여부 확인
6. CORS / Cookie 설정 확인
7. front API client / service 수정
```

back은 기본적으로 수정하지 않는다.

프론트 연동 중 계약 불일치가 있으면 다음 형식으로 보고한다.

```text
Mismatch:
- API:
- Back expects:
- Front currently sends:
- Recommended fix:
- Back change needed:
```

---

## Do Not Rules

다음은 피한다.

```text
- common rule
  1. back API 계약 확인 없이 front 타입을 임의 생성하지 않는다.
  2. front 연동 중 back 코드를 무단 수정하지 않는다.
  3. AGENTS.md 없이 Codex가 임의 스타일로 코드를 작성하게 두지 않는다.
  4. #===== 형태의 구분선 주석을 사용하지 않는다.
  5. 모든 영역에 setter를 절대 사용하지 않는다.
- adpater layer rule
  1. route path에서 {emojiId}, {productId}처럼 도메인명을 반복하지 않는다.
  2. 다른 BC와의 영역과의 의존성 관계를 가지지 않는다.
  3. 자신의 영역의 app 모듈의 의존성은 허용하나, infra, domain 모듈의 의존성은 허용하지 않는다.
  4. Request 요청은 api layer의 DomainConverter를 통해 이루어진다.
  5. try-catch 블록의 Exception 처리에 BusinessException의 catch 블록이 필수로 등록되어야한다.
- api layer rule
  1. app layer로 전달하는 Request 요청은 해당 레이어의 변환 계층에서 일어난다.
  2. Client에서 전달 받는 RequestDto의 검증을 import jakarta.validation.constraints를 통해 진행한다.
- port layer rule
  1. app, infra 모듈의 인터페이스를 구성한다.
  2. 외부 BC와의 연결을 위해 OutboundPort 인터페이스를 구성한다.
  3. Query/Commnad/TxnCommand/Result/Request/Response를 구성할 수 있는 usecase를 활용한다.
- app layer rule
  1. 상관 관계가 있는 BC와의 연결을 조율하는 레이어의 역할을 한다.
  2. 해당 메서드에 맞는 규칙을 처리한다.
- wiring layer rule
  1. 최소한의 DI로 구성한다.
  2. 공통적으로 Clock 또는 AWS Infra는 상위 모듈에서 의존받아 처리한다.
- infra layer rule
  1. DomainServiceImplV1는 :port의 DomainServiceV1 계약을 구현할 수 있다. Query/Command/Txn 수식어를 허용한다. ex) ProductCommandServiceImplV1
  2. DomainRepositoryV1 / DomainRepositoryImplV1 대신 DomainDdbAdapterV1를 사용한다. Query/Command/Txn 수식어를 허용한다.
  3. DdbAdapterV1는 low-level DynamoDbClient만 사용하며 별도 인터페이스를 구현하지 않는다. 구현체 직접 DI는 infra ServiceImplV1에서만 수행한다.
  4. DdbAdapterV1의 검증은 DomainValidator가 수행한다. ex) EmojiValidator
  5. QueryDdbAdapterV1에서는 조회만 일어나게 한다.
  6. QueryDdbAdapterV1에서는 full table scan이 일어나지 않게 한다.
  7. CommandDdbAdapterV1의 단순 조회 로직은 Service/app에서 조회 Adapter를 통해 처리한다.
  8. 여러 BC의 port를 의존하지 않는다.
- domain layer rule
  1. 도메인만의 Exception 처리를 구성한다.
  2. 조회가 자주 일어날 필드에 GSI를 구성한다.
  3.
```

---

## Preferred Work Process For Codex

Codex는 back 작업 시 다음 순서를 따른다.

```text
1. 관련 Handler 확인
2. Route path 확인
3. Request DTO 확인
4. Response DTO 확인
5. ApplicationService 계약 확인
6. Repository / infra 수정 필요 여부 확인
7. 실제 수정 범위 산정
8. 최소 변경으로 구현
9. compile / test 가능한지 확인
10. 변경 요약 제공
```

### Back 작업 1,2번 상세

1. 관련 Handler 확인
   - 사용자가 특정 모듈을 말하면 해당 Gradle module의 `:adapters:lambda` 모듈을 먼저 확인한다.
   - 예: `user` 모듈이면 Gradle path는 `:user:adapters:lambda`이고, `settings.gradle`의 project name 기준 예시는 `user-adapters-lambda`이다.
   - Handler는 해당 `:adapters:lambda` 모듈 안의 `*Handler.class`를 기준으로 확인한다.
   - 예외: `user`의 로그인 프로세스는 AWS Cognito와 연결되어 있으므로, 일반 `:user:adapters:lambda`가 아니라 Cognito UserPool trigger 모듈을 우선 확인한다. 현재 `settings.gradle` 기준 Gradle path는 `:user:triggers:cognito-userpool`이다.

```text
// adapters:lambda leaf name 충돌 방지를 위해 아래와 같은 표현 사용
project(":order:adapters:lambda").name = "order-adapters-lambda"
```

2. Route path 확인
   - Route path는 각 `:adapters:lambda` 모듈 안의 `*Handler.class` 선언 위 주석에 적힌 내용을 확인한다.
   - Handler 클래스 주석에 적힌 route를 우선 신뢰하고, 필요할 때만 추가 설정 파일을 좁게 확인한다.


## Encoding / Korean Text Rules

이 프로젝트는 한글 문자열을 포함하므로 모든 텍스트 파일은 UTF-8로 읽고, 쓰고, 수정해야 한다.

### 반드시 지킬 것

1. Java, TypeScript, TSX, JSX, CSS, HTML, MD, JSON 파일을 수정할 때는 항상 UTF-8 인코딩을 유지한다.
2. 한글 주석, 한글 UI 문구, 한글 에러 메시지를 깨진 문자로 저장하면 안 된다.
3. PowerShell, Windows 콘솔 출력이 깨져 보이더라도 파일 내용이 실제로 깨졌다고 단정하지 않는다.
4. 파일을 수정하기 전/후에 한글 문자열이 포함된 파일은 UTF-8로 정상 저장되었는지 확인한다.
5. 기존 파일에 한글이 정상적으로 들어있다면, ASCII-only 방식으로 강제 변환하지 않는다.
6. 한글 JSX/TSX 리터럴을 `\uXXXX`로 바꾸지 않는다. 단, 파일 인코딩이 실제로 복구 불가능하게 깨져 있고 사용자가 명시적으로 허용한 경우에만 예외로 한다.
7. 깨진 한글을 발견하면 임의로 추측해서 복구하지 말고, 주변 코드/기존 UI 문구/요청 내용을 기준으로 최소 수정한다.
8. 파일 전체를 재생성할 때도 UTF-8로 저장한다.
9. Windows 환경에서는 PowerShell 기본 출력 인코딩 문제와 실제 파일 인코딩 문제를 구분한다.
10. `node_modules`, `build`, `dist`, `.gradle`, `.idea`, `.vscode`, `out` 디렉토리의 생성 파일은 인코딩 수정을 위해 건드리지 않는다.

### 파일 수정 전 확인 명령 예시

가독성 좋은 코드를 선호함.
Windows PowerShell에서는 필요하면 아래 명령으로 콘솔 출력 인코딩을 UTF-8로 맞춘다.

```powershell
chcp 65001
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

## Frontend Integration Work Process
### 프론트 연동 작업 순서

```text
1. back API 계약 확인
  - 도메인 모듈 안의 docs/domain-api-documentation.md 파일을 참고할 것
  - ex) order/docs/order-api-documentation.md
2. front API client 구조 확인
3. front type / interface 확인
4. service 함수 추가
5. page / component 연결
6. env base URL 확인
7. build / test 실행
8. mismatch 또는 TODO 정리
```

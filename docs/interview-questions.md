# 면접 연습

## 질문

### 백엔드 개발자 질문

- **Q1.** 프론트가 S3에 파일을 직접 업로드하는 흐름을 순서대로 설명해 주세요. File Lambda는 S3 Presigned PUT URL을 어떻게 생성하고 무엇을 반환하나요? 업로드가 끝나면 파일 메타데이터를 저장하기 위해 프론트가 별도 API를 호출하나요?
- **Q2.** S3 직접 업로드 후 프론트가 파일 등록 API를 별도로 호출하는 방식과, URL 발급 때 Outbox에 작업을 남겨 백엔드가 비동기로 등록하는 방식은 무엇이 다른가요?
- **Q3.** 프론트, 백엔드, S3에서 파일 크기를 각각 어떻게 제한하나요?
- **Q4.** 발급·파일 전송·상품 등록 성공을 각각 어떻게 판단하나요? 한 번의 try/catch로 처리할 수 있나요?
- **Q5.** S3 PUT이 403이면 어디부터 확인하나요? CORS와 OAC는 어떤 경우에 관련되나요?
- **Q6.** Presigned URL이 유출되면 한 번만 쓸 수 있나요?
- **Q7.** S3 PUT이 성공하면 상품 등록도 끝난 건가요? 이미지 세 장 중 두 장만 올렸다면요?

- **Q14.** 주문 준비의 DynamoDB 트랜잭션과 결제 Outbox의 `ver` 조건은 각각 어떤 실패를 막나요? 둘 다 있어도 쓰기 직후 GSI에서 이전 값이 보일 수 있나요?
- **Q15.** 마이페이지의 Product와 Order 요약은 한 요청에서 어떻게 만들어지나요? 결제 완료 직후 마이페이지 주문 상태가 이전 값이라면 어느 단계부터 보겠어요?
- **Q16.** Cognito에 위임한 책임과 백엔드에 남긴 책임을 설명해 보세요. 어떤 요구라면 쿠키 세션 대신 HTTP API JWT Authorizer를 선택하겠어요?
- **Q17.** 쿠키가 없는 요청, 세션이 만료된 쿠키를 보낸 요청, 일반 회원의 관리자 API 요청을 어떻게 구분하나요? 프론트는 어떤 경우에 갱신하나요?
- **Q18.** 역할을 변경했는데 로그인한 사용자의 권한이 그대로라면, User 레코드부터 실제 인가까지 무엇을 확인하나요?

### 클라우드 엔지니어 질문

- **Q8.** CloudFront 뒤에 비공개 S3를 둘 때 OAC는 어떤 문제를 해결하나요? 누가 어디로 보내는 요청에 서명하나요?
- **Q9.** SigV4 서명이 유효하면 어떤 CloudFront 배포든 S3에서 파일을 읽을 수 있나요?
- **Q10.** 브라우저가 CloudFront로 이미지를 요청하면 S3는 매번 호출되나요? 실제 요청 경로를 설명해 보세요.
- **Q11.** OAC를 붙이면 CloudFront URL도 로그인한 사용자만 열 수 있나요?
- **Q12.** OAC와 Presigned URL은 둘 다 서명을 쓰는데, MeMeowHub에서는 언제 각각 쓰나요?
- **Q13.** 배포 후 CloudFront를 통해 이미지를 열었는데 403이 발생하면 어떤 순서로 확인하나요?

- **Q19.** User API의 900초 캐시와 Order API의 캐시 없음은 로그아웃 반영에 어떤 차이를 만들까요? 즉시 폐기가 필요한 기능이면 무엇을 바꾸겠어요?
- **Q20.** 세션용 KMS 키가 자동 회전된 뒤 기존 refresh token을 어떻게 복호화하나요? 세션 ID나 Cognito refresh token은 어떤 조건에서 바뀌나요?
- **Q21.** Cognito가 로그인에 약 1초를 추가한다는 주장을 검증하려면 어떤 구간을 어떻게 측정하겠어요? 어떤 비용 항목까지 비교하나요?

### MeMeowHub 실무 면접 질문

일반 주문은 `POST /v2/orders/prepare`, 기본 폭주 주문은 General 스택의 이모지 폭주 경로, Best Practice는 전용 이모지 폭주 스택을 기준으로 한다. [일반 주문 인프라 그림](project-interview-guide.md#일반-주문-인프라) · [Best Practice 폭주 주문 인프라 그림](project-interview-guide.md#best-practice-폭주-주문-인프라)

- **Q22.** 일반 주문에서도 `202 Accepted`가 내려오는 경우가 있나요?
- **Q23.** 그럼 이모지 폭주 주문에서 `202`를 받으면 바로 결제할 수 있나요?
- **Q24.** 같은 이모지에 주문이 몰렸다면 소비 Lambda의 최대 동시성을 10에서 32로 올리는 것만으로도 빨라지지 않을까요?
- **Q25.** 그룹을 나누면 같은 이모지에 들어온 주문의 선착순도 유지되나요?
- **Q26.** 주문 요청에 500이 오거나 타임아웃이 났는데, 실제로는 큐에 들어갔을 수도 있잖아요. 그때는 어떻게 하시겠어요?
- **Q27.** FIFO 메시지 여러 건을 한 번에 읽다가 중간에 실패하면요?
- **Q28.** 타임세일에서 실물 상품 재고가 하나 남았는데 주문 두 건이 동시에 들어오면, 어디에서 초과 판매를 막나요?
- **Q29.** 결제사에서는 승인이 됐는데 내부 DB에 저장하지 못하면 어떻게 복구하나요?
- **Q30.** Best Practice로 전환한 뒤 문제가 생겨 롤백했다고 해볼게요. 이미 Best Practice에 들어간 주문은 어떻게 되나요?
- **Q31.** 큐와 Lambda를 따로 뒀으면 폭주 주문 쪽 장애가 일반 주문으로 번질 가능성도 줄어드나요?
- **Q32.** 부하 테스트에서 어떤 결과가 나왔고, 무엇이 개선됐다고 설명할 수 있나요?
- **Q33.** 접수율은 높은데 주문 확인율이 낮다면 어디부터 보시겠어요?
- **Q34.** 주문 금액을 프론트에서 이미 계산했는데, 결제 Lambda에서 주문을 다시 조회하는 이유가 있나요?
- **Q35.** PG가 승인했을 수도 있는데 응답을 못 받았다면 왜 승인부터 다시 호출하지 않나요?
- **Q36.** 주문이나 결제는 DB에 저장됐는데 SQS 발행이 실패하면 어떻게 복구하나요?
- **Q37.** 소비 Lambda가 예외 처리도 못 하고 종료되면요? DLQ에 들어간 메시지는 바로 다시 보내면 되나요?
- **Q38.** 상품명 검색과 자연어 추천을 같은 벡터 검색으로 처리하면 더 단순하지 않나요?
- **Q39.** 벡터 인덱스에 이미 검색 차단된 상품이 남아 있으면 결과에 보일 수도 있지 않나요?
- **Q40.** 300초 안에 주문이 보이지 않은 요청은 실패 건수로 넣었나요?
- **Q41.** 이 실험으로 결제까지 처리할 수 있는 최대 트래픽도 알 수 있나요?
- **Q42.** 행사 종료 직전에 접수됐는데 큐에서 꺼낼 때는 이미 행사가 끝났다면 어떻게 되나요?
- **Q43.** 행사 종료 뒤에도 상태 조회와 결제를 어떻게 Burst 쪽으로 연결하나요?
- **Q44.** `searchable`과 `searchBoostScore`를 원본 Product에서 관리하면 어떤 문제가 생기나요?
- **Q45.** 상품 수정 이벤트는 계속 반영해야 하잖아요. 노출 값만 어떻게 보호하나요?
- **Q46.** 앱 안에서는 상품 상세가 열리는데 같은 주소로 직접 들어가거나 새로고침하면 왜 403이나 404가 날 수 있나요?
- **Q47.** 그 방식이면 JS가 빠져도 응답 상태가 200일 수 있겠네요. 배포 결과는 어떻게 확인하나요?

## 답안

### 백엔드 개발자 답안

**개별 답안 A1.**
프론트에서 S3 직접 업로드를 하기 위해 PresginedUrl이 필요함으로,
PresignedUrl을 요청/응답 받는 File Lambda를 사용자 권한 검증을 하고
sdk S3Presginer#presignedPutObejct 메서드를 통해 실제 PresignedUrl을 요청하며
응답은 url, key, header등을 백엔드에서 응답 받은 뒤, Frontend에서 S3 업로드를 합니다.
그리고 메타데이터 저장을 위해 새로이 Frontend에서 호출하는 것이 아닌
presign 업로드 요청 API를 통해 FileOutbox를 DynamoDb 안에 
TransWrite하여, Outbox를 스트림/소비하는 람다를 통해 file meta data를 저장하는 비동기 흐름으로 저장됩니다.

**A1.** 현재 상품 초안과 판매자 증빙 화면에서는 다음 순서로 처리한다.

1. **URL 발급** — 프론트는 `POST /v1/uploads/presign`에 파일명·MIME 타입·크기와 작업 유형·데이터를 보낸다. 발급 Lambda는 인증과 업로드 정책을 확인하고, AWS SDK의 `S3Presigner.presignPutObject()`로 지정한 S3 객체 키에 쓸 수 있는 기한부 URL을 만든다. 예상 객체 키와 후속 작업을 Outbox에 기록하고 `uploadIntentId`와 파일별 `url`·`key`·`headers`를 반환한다.
2. **S3 직접 업로드** — 프론트는 반환된 URL과 필요한 헤더를 사용해 파일 바이트를 S3로 직접 `PUT`한다.
3. **파일 메타데이터 저장** — Outbox 소비 Lambda가 예상 객체의 업로드를 확인하고 File 테이블에 메타데이터를 저장한다. 상품 초안은 이후 옵션 재고와 상품 초안까지 생성한다. 별도 등록 API인 `POST /v1/uploads/`와 `RegisterUploadedFilesHandler`도 구현되어 있다. 판매자 신청 화면에는 해당 API를 호출하는 `registerRoleDocs()` 함수가 남아 있지만, 현재 제출 흐름은 S3 PUT에서 마무리되고 등록은 Outbox가 이어간다.

[발급 서비스](../file/app/file-app/src/main/java/com/memecommerce/file/app/FileApplicationServiceImplV1.java) · [S3 서명 구현](../file/infra/file-s3-infra/src/main/java/com/memecommerce/file/infra/s3/service/PresignServiceImplV1.java) · [상품 초안 업로드](../../multi-module-project-front/prod-frontend/src/common/api/uploadProductDraftFiles.ts) · [판매자 신청 화면](../../multi-module-project-front/prod-frontend/src/features/users/pages/UserSellerApplyPage.tsx) · [Outbox 소비](../file/app/file-event-app/src/main/java/com/memecommerce/file/app/event/FileEventApplicationServiceImplV1.java) · [별도 등록 Lambda](../file/adapters/lambda-create/src/main/java/com/memecommerce/file/adapters/lambda/create/RegisterUploadedFilesHandler.java)

**A2.** 두 방식 모두 파일은 브라우저가 S3에 직접 `PUT`한다. 별도 등록 방식은 프론트가 업로드 성공 후 `POST /v1/uploads/`를 호출한다. 현재 상품 초안과 판매자 증빙 흐름은 발급 시 Outbox에 작업을 기록하고, 소비 Lambda가 S3 객체를 확인한 뒤 File 메타데이터를 저장한다. **등록 API 호출 제거 · Outbox · S3 객체 확인 · 비동기 재시도**가 핵심이다. [별도 등록 핸들러](../file/adapters/lambda-create/src/main/java/com/memecommerce/file/adapters/lambda/create/RegisterUploadedFilesHandler.java) · [Outbox 소비 구현](../file/app/file-event-app/src/main/java/com/memecommerce/file/app/event/FileEventApplicationServiceImplV1.java)

**A3.** 프론트는 공통 발급 함수에서 빈 파일과 5 또는 10 MiB를 넘는 파일을 차단한다. 백엔드는 선언된 크기를 유형별로 다시 검사하고, 승인된 길이를 `Content-Length`에 넣어 PUT을 서명한다. 로컬 SDK 발급 결과에서 `content-length`가 서명된 헤더에 포함되는 것을 확인했다. 브라우저는 이 헤더를 직접 설정하는 대신 `File` 본문을 보내며, 길이는 브라우저가 관리한다. S3 단일 PUT의 서비스 상한은 AWS 문서 기준 5 GB다. 프로젝트의 파일별 상한은 그보다 작다. [프론트 검사](../../multi-module-project-front/prod-frontend/src/features/files/api/presignUploads.ts) · [백엔드 유형별 정책](../file/domain/file-domain/src/main/java/com/memecommerce/file/domain/policy/FileUploadPolicy.java) · [S3 단일 PUT 상한](https://docs.aws.amazon.com/AmazonS3/latest/userguide/upload-objects.html)

**A4.** 발급은 백엔드 응답을 확인하고 URL·키를 추출한다. 전송은 URL별 PUT의 HTTP 성공을 확인한다. 상품과 이모지 초안에서는 프론트가 모든 PUT 완료를 기다린 후 업로드 완료와 비동기 등록 예정임을 안내한다. 도메인 등록 성공은 서버 워커의 처리 결과로 판단한다. `try/catch`는 프론트 요청 중 발생한 오류를 UI에 표시하는 수단이며, 화면의 같은 호출 스택에서 이미 분리된 워커의 성공이나 실패까지 알 수는 없다. [상품·이모지 업로드](../../multi-module-project-front/prod-frontend/src/common/api/uploadProductDraftFiles.ts) · [초안 화면 피드백](../../multi-module-project-front/prod-frontend/src/common/pages/ItemCreateDraftPage.tsx) · [파일 이벤트 서비스](../file/app/file-event-app/src/main/java/com/memecommerce/file/app/event/FileEventApplicationServiceImplV1.java)

**A5.** 브라우저 네트워크 탭에서 세 요청을 구분한다. 발급 POST가 실패하면 API Gateway·백엔드의 세션·권한·CORS를 확인한다. S3의 OPTIONS가 실패하면 대상 버킷 CORS의 프론트 Origin, PUT 메서드, 요청 헤더 허용 여부를 확인한다. 실제 S3 PUT이 403이면 S3 오류 코드를 기준으로 서명 불일치, 만료, 사용한 메서드·헤더, 서명 주체의 권한과 버킷 정책을 확인한다. 이 경로는 S3 REST URL에 직접 PUT하므로 CloudFront OAC는 정적 콘텐츠를 CloudFront가 읽는 경로에 해당한다. [버킷·API CORS 정의](../infra/cfn/file/file.yml) · [AWS 서명 URL 오류 확인](https://docs.aws.amazon.com/AmazonS3/latest/userguide/PresignedUrlUploadObject.html)

**A6.** URL을 가진 사람이 유효기간과 서명 조건을 충족하면 재사용할 수 있다. 현재 구현은 서명 기간을 10분으로 요청한다. 같은 객체 키에 다시 PUT하면 저장된 객체를 덮어쓸 수 있으므로 공유나 로그 노출을 피한다. [AWS Presigned URL 사용 범위](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html)

**A7.** 상품 초안 업로드에서는 URL을 발급할 때 작업과 예상 S3 키들을 Outbox에 기록한다. 흐름은 **DynamoDB Outbox → DynamoDB Streams → 발행 Lambda → SQS → 소비 Lambda → S3 객체 확인 → 상품 초안 저장**이다. S3 PUT 성공은 파일 저장을 의미한다. 소비 시점에 예상 파일이 빠져 있으면 상품 초안을 아직 생성하지 않는다. 판매자 증빙처럼 PUT 후 파일 등록 API를 별도로 호출하는 경로도 있다. [발급과 Outbox 저장](../file/app/file-app/src/main/java/com/memecommerce/file/app/FileApplicationServiceImplV1.java) · [Streams·SQS 매핑](../infra/cfn/file/file.yml)

**A14. 나의 답안**
TransWrite는 주문 테이블의 정합성
ver는 낙관적 락을 의미한다.
여기서 TransWriteItems를 이용하여, 
Order/OrderSummary/OrderOutbox를 한 번에 테이블에 저장하고 
id가 중복되지 않는 테이블 row로 저장한다.
ver는 앞서 말한 낙관적 락을 의미하는데, 
RequestDto 안에서 또는 findById를 통해 저장되어있는 ver을 받아서 
똑같은 버전의 주문 테이블의 요청을 허용하지 않도록 하는 역할을 한다.

**A14.** 
주문·예약·재고 예약·Outbox처럼 함께 쓰여야 하는 항목은 
`TransactWriteItems`로 전체 성공 또는 전체 실패를 보장한다.
결제 Outbox의 처리권 획득은 예상 상태와 
`ver`가 모두 맞을 때만 갱신하고 버전을 올린다. 
후발 작업이 오래된 버전으로 갱신하려 하면 실패하므로 
현재 상태와 기존 처리 결과를 확인하고 재시도 가능 여부를 판단한다. GSI의 지연은 두 쓰기 제어와 별개다. [DynamoDB 정합성 정리](project-interview-guide.md#dynamodb-조회와-쓰기-정합성)

**A15.** 마이페이지 Lambda가 같은 요청에서 Product 건수와 Order 상태별 요약·최근 최대 6건 등 일곱 도메인의 조회 포트를 순차 호출한다. 결제 후 주문 상태는 결제 확인 이벤트를 주문 소비자가 처리하면서 바뀐다. 이전 값이 보이면 이벤트 발행과 소비 성공, 주문 상태와 요약 반영, 조회 경로의 인덱스 반영 여부 순서로 확인한다. [마이페이지 흐름](project-interview-guide.md#마이페이지의-동기-조회와-비동기-갱신)

**A16.** Cognito는 Kakao OIDC 연동과 OAuth 코드 교환·토큰 수명을 맡는다. 백엔드는 사용자 매핑, 브라우저 쿠키와 세션 수명, 인가 컨텍스트와 소유권 검사를 맡는다. 무상태 API가 중심이고 액세스 토큰 만료 전 즉시 폐기 요구가 약하면 JWT Authorizer도 검토할 수 있다. 서버 세션이 필요하다면 역할 변경·폐기를 빠르게 반영할 경로와 그 조회 비용까지 설계해야 한다. [Cognito 도입 평가](project-interview-guide.md#api-인증-면접-포인트)

**A17.** `Cookie` 헤더 자체가 없으면 Gateway가 401을 반환한다. 헤더는 있고 캐시 미스에서 만료 세션을 확인하면 Authorizer의 거부로 403이 된다. 일반 회원의 관리자 요청은 Authorizer 통과 후 업무 Lambda에서 403이 된다. 현재 프론트는 로그인된 상태의 보호 호출이 받은 401만 자동 갱신 대상으로 처리한다. [401·403 대조](review-notes.md#72-401과-403이-생기는-지점)

**A18.** 먼저 역할 신청과 실제 User 역할 변경을 구분한다. 그다음 세션 레코드의 `role`, GSI에서 읽힌 값, Gateway에 캐시된 인가 컨텍스트, 업무 정책 순서로 확인한다. 재로그인이나 refresh 때 최신 역할로 세션을 저장한다. refresh는 같은 세션 ID를 쓰기 때문에 User API의 캐시가 남아 있으면 이전 역할이 사용될 수 있다. [역할 반영 검토](review-notes.md#73-캐시-로그아웃-역할-변경이-반영되는-시점)

### 클라우드 엔지니어 답안

**A8.** OAC는 CloudFront가 
**S3 원본에 파일을 요청할 때 사용하는 서명(= Http + AWS 검증) 설정**이다. 
브라우저가 CloudFront에 이미지나 HTML을 요청한다. 
CloudFront에 캐시가 없어서 S3에 원본을 요청하면, 
CloudFront가 자기 요청에 SigV4 서명을 붙인다. 
S3는 그 요청의 서명과 버킷 정책을 확인하고 허용된 경우 
파일을 반환한다. MeMeowHub는 S3 REST 원본에 
`SigningBehavior: always`를 설정한다. 
[AWS OAC 사용 방법](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html) · [파일 배포 스택](../infra/cfn/file/file.yml)

**A9. 나의 답안**
CF의 OAC SigV4 서명은 HTTP 요청과 AWS 자격 증명의 검증을 한 것인데, 
서명이 유효하다고 하더라도, S3의 버킷 정책이 무엇을 허용할 지 
결정함으로 서명이 유효하더라도 거부될 수 있다.
적용되기 위해서는 버킷 허용 정책 안에 
`s3:GetObject`, `AWS:SoruceArn`이 적용되어있어야한다.

**A9.**
서명은 요청을 보낸 AWS 주체와 요청 내용이 유효한지 확인하고,
**무엇을 허용할지는 S3 버킷 정책**이 결정한다.
이 프로젝트의 파일 배포 정책은 CloudFront 서비스 주체에 
`s3:GetObject`를 허용하면서 `AWS:SourceArn`이 
지정된 배포의 ARN과 일치할 때만 해당 허용을 적용한다.
예를 들어 사이트 A에 지정된 권한만 있다면, 
사이트 B가 자기 요청에 유효한 서명을 붙여도 A에 준 권한을 사용할 수 없다. 
[파일 버킷 정책](../infra/cfn/file/file.yml) · [AWS 버킷 정책 예시](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html#oac-permission-to-access-s3)

**A10. 나의 답안**
현 프로젝트 내부에 CF 캐시 무효화 설정이 존재하기에 
일정 시간 내에 중복된 파일을 불러온다면, 
캐시를 통해 파일을 캐시 히트하는 형식으로 설정되어있다.
만약 캐시가 설정이 없다면, 
캐시 미스 -> CF -> S3로 파일을 불러오는 형태로 설정되어있다.

**A10.** 
캐시에 파일이 있으면 CloudFront가 저장된 파일을 응답한다.
캐시가 미스이거나 만료돼 원본 확인이 필요할 때는 
`브라우저 → CloudFront → S3` 흐름이 되고,
OAC 서명은 마지막 구간에 붙는다. 
운영 프론트 설정에서는 브라우저가 `/index.html`을 요청하면 
Origin Path `/prod`가 붙어 S3의 `prod/index.html` 객체를 찾는다. 
Origin Path는 **어느 객체를 읽을지**,
OAC와 버킷 정책은 **그 요청을 허용할지**에 관계한다.
[운영 프론트 배포 설정](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml)

**A11. 나의 답안**
현 프로젝트에서는 CF로 들어오는 프론트 페이지 URL와 API 요청은 사용자 권한에 따른 조회 방식이 다르다. 예를 들어 관리자 페이지는 UserRole.ADMIN 권한만 들어올 수 있게 허용했다.

**A11.** CloudFront로 들어오는 사용자의 접근 조건은 뷰어 단계에서 따로 정한다. 이 프로젝트처럼 공개 프론트를 제공할 수 있으며, 로그인이나 역할 권한이 필요한 작업은 앱과 API에서 확인한다. CloudFront로 전달하는 파일 자체에 접근 제한이 필요하다면 서명된 CloudFront URL 또는 쿠키 같은 뷰어 제어를 별도로 검토한다. [AWS CloudFront 비공개 콘텐츠](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/PrivateContent.html)

**A12.** 파일을 **읽는 경로**에서는 CloudFront가 S3 요청에 서명하고 객체를 받아 뷰어에게 전달한다. 브라우저가 파일을 **업로드하는 경로**에서는 File Lambda가 특정 객체에 대한 PUT URL에 미리 서명하고, 브라우저가 그 URL로 S3에 직접 요청한다. 첫 번째는 서명된 원본 요청을 CloudFront가 보내고, 두 번째는 백엔드가 발급한 URL을 브라우저가 사용한다. [발급과 직접 PUT 흐름](review-notes.md) · [AWS S3 Presigned URL](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html)

**A13.** 먼저 브라우저가 요청한 호스트와 경로를 확인한다. CloudFront 경로라면 ① 대상 캐시 동작이 올바른 S3 REST 원본으로 연결되는지 ② Origin Path를 붙인 키가 실제 존재하는지 ③ OAC가 그 원본에 연결됐고 버킷 정책의 서비스 주체·`s3:GetObject`·`AWS:SourceArn`이 맞는지 확인한다. SPA 오류 매핑이 있는 배포에서는 이미지가 없는데도 HTML과 200이 올 수 있어 응답의 `Content-Type`도 함께 본다. 브라우저에서 S3로 직접 보내는 PUT의 403은 [Presigned URL 진단 노트](review-notes.md)에 정리한 순서로 확인한다. [CloudFront 오류 코드 매핑](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/custom-error-pages-response-code.html)

**A19.** 브라우저가 정상 로그아웃하면 쿠키를 지운다. 같은 쿠키가 다시 전달될 경우 User API는 최대 900초인 캐시의 남은 유효 시간에 기존 허용을 쓸 수 있다. Order API는 TTL 0이라 인가를 다시 실행하지만 세션 조회가 GSI이므로 삭제 반영 시차가 남는다. 즉시 폐기가 필요한 기능은 캐시를 끄고 강한 읽기가 가능한 권위 있는 조회 경로와 세션 무효화 정책을 함께 검토한다. [캐시·폐기 검토](review-notes.md#73-캐시-로그아웃-역할-변경이-반영되는-시점)

**A20.** 기존 키 ARN으로 암호문과 동일한 암호화 컨텍스트를 보내면 KMS가 이전 키 재료를 골라 복호화한다. 새 암호화에는 새 키 재료를 사용한다. 현행 앱의 갱신은 세션 ID를 유지하며, Cognito가 갱신 응답에 새 refresh token을 반환하면 그 값을 저장한다. [KMS 자동 회전 검토](review-notes.md#6-aws-kms-자동-키-회전과-세션-토큰)

**A21.** 브라우저의 로그인 전체 시간과 콜백의 Cognito 코드 교환·User 조회·KMS 암호화·DynamoDB 저장 시간을 분리한다. 갱신·일반 보호 요청도 각각 측정하고 캐시 히트·미스와 Lambda 콜드·웜을 구분해 p50·p95를 비교한다. Cognito User Pool 과금과 API Gateway·Lambda·DynamoDB·KMS 및 실제 네트워크 경로 비용을 함께 본다. 비교 측정 전에는 약 1초를 추가 지연으로 단정할 수 없다. [Cognito 요금](https://aws.amazon.com/cognito/pricing/) · [검증 실습](review-notes-questions.md)

### MeMeowHub 실무 면접 답안

**A22.** 네. 현재 `/v2/orders/prepare`에서는 요청 항목이 하나이고 그 유형이 `PRODUCT`이면 FIFO 큐에 접수한 뒤 `202`를 반환합니다. 그 외 지원하는 요청은 주문 준비를 동기로 처리하고 결과를 `200`으로 돌려줍니다.

**A23.** `202`는 주문 요청을 접수했다는 뜻입니다. 클라이언트는 상태를 조회해서 주문 준비가 성공했는지 확인하고, 주문 상세에서 실제 주문을 확인한 뒤 결제 승인으로 넘어갑니다. [일반 주문 API와 상태 조회](backend-api-spec.md#order) · [Burst 결제 승인](../payment/docs/burst-payment-process.md)

**A24.** General에서는 같은 이모지의 주문이 모두 같은 FIFO 그룹에 들어갑니다. 그룹 안에서는 순차로 소비되기 때문에 최대 동시성을 높여도 그 그룹을 처리하는 Lambda 수는 늘지 않습니다. Best Practice에서는 구매자와 이모지의 조합으로 그룹을 나눠 서로 다른 구매자의 주문을 병렬로 처리할 수 있습니다.

**A25.** 구매자·이모지 그룹 안에서는 순서가 유지됩니다. 구매자가 다르면 그룹도 달라져 같은 이모지의 주문이라도 먼저 들어온 요청이 나중에 처리될 수 있습니다. 상품 전체의 선착순이 요구사항이라면 그룹을 나누기 전에 그 순서를 어디까지 보장할지 정해야 합니다. [FIFO 그룹과 실측 병목](../order/docs/burst-emoji-item-order-comparison.md#general-인프라-한계와-cost-optimizer의-개선-범위)

**A26.** 먼저 같은 `Idempotency-Key`로 상태를 조회해서 접수 기록이 있는지 확인하겠습니다. 다시 요청해야 한다면 같은 키와 같은 주문 내용을 보냅니다. 서버는 같은 키에 다른 주문 내용이 들어오면 거부하고, 큐 발행과 주문 준비의 재시도 상태는 각각 관리합니다.

**A27.** 재시도해야 하는 오류라면 그 메시지에서 처리를 멈추고, 실패한 메시지와 아직 처리하지 않은 뒤쪽 메시지를 함께 실패 목록에 넣습니다. 처리에 성공한 앞쪽 메시지는 목록에서 제외합니다. 이렇게 하면 뒤쪽 메시지가 실패한 메시지보다 먼저 처리되는 상황을 피할 수 있습니다. [접수와 발행 구현](../order/infra/order-prepare-infra/src/main/java/com/memecommerce/order/infra/prepare/queue/CostOptimizedEmojiItemOrderQueueServiceImplV1.java) · [FIFO 소비 구현](../order/adapters/lambda-consumer-event/src/main/java/com/memecommerce/order/adapters/lambda/burst/prepare/ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler.java)

**A28.** DynamoDB에서 재고를 예약할 때 막습니다. 가용 재고가 요청 수량 이상일 때만 차감하도록 쓰기 조건을 걸고, 주문·예약·재고 예약·Outbox 기록을 한 트랜잭션으로 묶습니다. 먼저 재고를 예약한 주문만 성공하고, 다른 주문은 재고 조건을 충족하지 못해 트랜잭션이 취소됩니다.

**A29.** 같은 멱등 키와 결제 키로 재시도합니다. 기존 PG 승인 결과와 내부 결제 상태를 확인한 뒤 필요한 저장 처리를 이어갑니다. 결제사가 승인한 시점과 내부 DB에 저장한 시점 사이에 장애가 날 수 있어서, 재시도에서도 같은 결제를 식별할 수 있어야 합니다. [주문 쓰기 정합성](project-interview-guide.md#dynamodb-조회와-쓰기-정합성) · [Burst 결제 승인](../payment/docs/burst-payment-process.md)

**A30.** 테스트 라우터가 첫 접수 경로를 원장에 기록합니다. 롤백 이후 새 주문은 General로 보내고, 이미 Best Practice에 접수된 주문은 그곳에서 계속 조회하고 재시도합니다. FIFO와 DLQ, 접수·재시도 테이블에 미완료 작업이 없는지 확인한 뒤 드레이닝을 마무리합니다.

**A31.** 큐와 소비 Lambda에서 발생하는 적체는 각 경로에서 관리할 수 있습니다. 다만 Session·Catalog·Orders·Order Outbox는 공유합니다. 예를 들어 Orders 쓰기가 스로틀되면, 같은 테이블을 쓰는 일반 주문도 영향을 받을 수 있습니다. [Blue–Green 전환 운영](../scripts/burst-best-practice-emoji-item/README.md#blue-green-test-entry-point)

**A32.** General에서 50건씩 다섯 번 보냈을 때 250건 중 217건이 `202`를 받았고, 300초 안에 주문까지 확인된 건은 40건이었습니다. 첫 1초 실제 발송량은 평균 21.6건이었고, 관측 기한을 넘긴 주문의 최종 결과는 확인되지 않았습니다. Cost Optimizer는 별도로 두 번 측정했는데, 두 번 모두 100 RPS를 2초 동안 유지하면서 200건 전부의 주문을 확인했습니다. 구성마다 실제 발송 조건이 달라 개선율을 계산하려면 조건을 맞춰 다시 측정해야 합니다. Best Practice의 100 RPS × 5초는 문서에 정의된 테스트 시나리오입니다.

**A33.** 먼저 실제 발송률을 확인하고, 접수 p95와 주문 확인 p95, 300초 내 주문 확인율을 같이 봅니다. 접수는 빠른데 주문 확인이 늦다면 큐에 작업이 쌓이는지, 소비 Lambda가 실제로 몇 개까지 동시에 실행됐는지, DynamoDB에서 스로틀이 발생했는지 순서대로 보겠습니다. [부하 실측과 해석](../order/docs/burst-emoji-item-order-comparison.md) · [Best Practice 부하 조건](../scripts/burst-best-practice-emoji-item/README.md#부하-테스트)

**A34.** 결제에 사용할 금액과 주문 소유자를 서버에서 확인하기 위해서입니다. 주문 DB에서 주문을 읽고 요청한 사용자가 소유자인지 확인한 다음, 저장된 주문 총액으로 PG 승인을 요청합니다. PG 응답도 주문 정보와 맞는지 검증하고, 결제 레코드와 `PAYMENT_CONFIRMED` Outbox는 하나의 DynamoDB 트랜잭션으로 저장합니다.

**A35.** 재시도 경로에서는 같은 결제 키로 PG의 기존 결과부터 조회합니다. 주문 ID와 결제 키가 일치하고 PG 상태가 `DONE`이면 내부 저장을 이어갑니다. 조회 결과가 아직 확정되지 않았다면 성공으로 처리하지 않습니다. 내부에 결제와 Outbox가 저장된 뒤에는 워커가 주문을 `PAID`로, 재고 예약을 `CONSUMED`로 반영합니다. [결제 승인 서비스](../payment/app/payment-app/src/main/java/com/memecommerce/payment/app/ConfirmOrderPaymentApplicationServiceImplV1.java) · [로컬 연계 검증](../payment/docs/burst-order-payment-local-tests.md)

**A36.** 업무 레코드와 Outbox를 같이 저장해 발행할 이벤트를 남깁니다. 기존 결제 발행 경로는 예외가 나면 `PROCESSING`에서 `PENDING`으로 돌려 Stream 재전달에서 다시 발행할 수 있게 했습니다. 재시도 저장소를 사용하는 경로는 발행과 소비 작업을 각각 선점하고, 실패 코드와 다음 시도 시각을 작업에 기록합니다.

**A37.** 워커가 강제 종료되면 예외 처리로 상태를 되돌릴 수 없으므로, 선점 기한과 토큰을 확인해야 합니다. 기한이 지나 다시 선점할 수 있게 하고, 이전 워커의 늦은 완료 요청은 토큰과 기한 조건으로 막습니다. DLQ에서는 재전송 전에 결제·주문·예약 상태를 대조하겠습니다. 주문이 이미 `PAID`이고 예약이 `CONSUMED`라면 재고를 다시 차감하지 않고 남은 처리만 이어가야 합니다. [Outbox 처리 서비스](../payment/infra/payment-infra/src/main/java/com/memecommerce/payment/infra/service/PaymentOutboxProcessorServiceImplV1.java) · [선점 조건](../payment/infra/payment-infra/src/main/java/com/memecommerce/payment/infra/repository/PaymentOutboxDdbAdapterV1.java) · [재전달 테스트 범위](../payment/docs/burst-order-payment-local-tests.md)

**A38.** 두 요청에서 좋은 결과의 기준이 다릅니다. 상품명을 입력한 사용자는 제목이 맞는 상품을 기대하므로, 정확 이름 인덱스와 `TITLE` 벡터 후보를 합친 뒤 문자 n-gram과 자카드 유사도로 제목을 확인합니다. ‘집들이 선물 추천해 줘’처럼 용도를 말한 경우는 제목에 같은 단어가 없어도 적절한 상품이 있을 수 있어 `RECOMMENDATION` 문서의 의미 후보를 활용합니다.

**A39.** 벡터 검색에서 받은 것은 후보입니다. 응답에 넣기 전에 최신 카탈로그를 읽어 공개·노출 상태와 가격·옵션 조건을 확인하고, 통과한 상품에만 부스트와 광고 표시를 적용합니다. 반대로 새 상품이 색인 지연으로 후보에 들어오지 않으면 이 검증 단계에서 되살릴 수 없습니다. 상품명 검색의 정확 이름 인덱스는 벡터 후보 누락을 줄이는 별도 경로입니다. [상품명 검색 구현](../commerce-catalog/app/commerce-catalog-search-app/src/main/java/com/memecommerce/commerce/catalog/app/search/SearchCommerceCatalogApplicationServiceImplV1.java) · [추천 검색 구현](../commerce-catalog/app/commerce-catalog-search-app/src/main/java/com/memecommerce/commerce/catalog/app/search/SearchRecommendedCommerceCatalogPageApplicationServiceImplV1.java) · [벡터 검색 설계](../commerce-catalog/docs/catalog-vector-search-design.md)

**A40.** 관측 기한 안에 상태가 확정되지 않으면 미확인으로 집계했습니다. 상태가 대기 중이거나 주문 조회가 일시적으로 404·500이면 그 시점의 조회 결과만 확인된 겁니다. 같은 접수 ID와 멱등 키로 접수 상태를 조회하고, 주문 ID를 얻으면 주문 상세까지 대조해야 실제 결과를 확인할 수 있습니다.

**A41.** 이 실험의 완료 기준은 주문 행을 확인하는 시점까지입니다. 결제까지 포함하려면 PG 승인, 내부 결제 기록, 주문 `PAID` 반영 시점을 각각 관측하고 중복 승인이나 실패 후 복구도 함께 확인하겠습니다. 실제 발송률과 관측 기한을 고정한 뒤 결제 완료율과 전체 지연을 비교하겠습니다. [부하 측정의 완료 기준](../order/docs/burst-emoji-item-order-comparison.md#측정-단계와-판정) · [Burst 결제 승인](../payment/docs/burst-payment-process.md)

**A42.** 신규 접수 가능 여부는 서버가 접수 시각을 기준으로 판단합니다. Burst 상품 메시지에 담긴 접수 시각과 캠페인 ID를 소비에서도 사용하므로, 행사 안에 받은 주문의 판매 조건을 워커가 메시지를 꺼낸 시각으로 다시 판단하지 않습니다. 행사 종료 뒤에는 신규 접수를 막고 기존 접수는 드레이닝 단계에서 처리합니다.

**A43.** Dispatcher가 사용자와 멱등 키로 접수 원장을 조회합니다. 기존 접수의 상태 요청은 원장에 기록된 Burst 상태 경로로 전달합니다. 주문 ID가 확인되면 원장에 연결하고, 결제 라우팅에서도 그 기록이나 주문의 저장 범위를 확인합니다. 같은 멱등 키에 다른 본문이 들어오면 충돌로 처리합니다. [타임세일 Dispatcher](../infra/runtime/time-sale/runtime.py) · [행사 상태 전이](../infra/runtime/time-sale/lifecycle.py) · [Burst 상품 소비 구현](../order/app/order-burst-prepare-app/src/main/java/com/memecommerce/order/app/burst/prepare/BurstPrepareProductOrderApplicationServiceImplV1.java)

**A44.** Product는 상품 원본을 관리하고, CommerceCatalog는 실제 검색 노출을 결정합니다. 두 경로가 같은 노출 값을 쓰면, 관리자가 숨긴 뒤에 상품 수정 이벤트가 늦게 도착해 예전 노출 값으로 덮어쓸 수 있습니다. 그래서 관리자 차단과 부스트 정책의 쓰기 책임을 CommerceCatalog에 뒀습니다.

**A45.** 원본 이벤트가 이름이나 가격 같은 카탈로그 필드를 갱신하더라도, `searchable` 같은 정책 필드는 기존 값이 있으면 보존합니다. 관리자 차단은 별도 경로에서 조건부로 갱신하고 감사 정보를 남깁니다. 검색에서도 최신 노출 상태를 확인하므로 색인에 남은 예전 후보를 걸러낼 수 있습니다. [카탈로그 API](../commerce-catalog/docs/commerce-catalog-api-documentation.md) · [노출 차단 저장 구현](../commerce-catalog/infra/commerce-catalog-infra/src/main/java/com/memecommerce/commerce/catalog/infra/repository/CommerceCatalogModerationDdbAdapterV1.java) · [정책 이관 기록](backend-interview-star-stories.md)

**A46.** 앱 안에서는 React Router가 URL을 처리합니다. 직접 들어가면 CloudFront가 S3 원본에 그 경로의 객체를 요청하는데, S3에는 상품 상세 URL에 해당하는 HTML 파일이 없습니다. 운영 배포에서는 원본의 403·404를 `/index.html`로 매핑합니다. CloudFront가 Origin Path `/prod`를 붙여 S3에서 `prod/index.html`을 가져오면, React Router가 브라우저의 원래 URL을 보고 상품 상세 화면을 엽니다.

**A47.** 상태 코드와 `Content-Type`을 함께 확인합니다. 상세 URL은 HTML이 와야 하고, JS 파일 URL은 실제 자바스크립트 응답이어야 합니다. 배포에서는 해시가 붙은 정적 자산에 장기 캐시를 설정하고, `index.html`에는 `no-store`를 설정합니다. SPA 오류 매핑의 최소 TTL은 0으로 두고, 배포할 때 대상 경로를 무효화합니다. [운영 프론트 배포 워크플로](../../multi-module-project-front/.github/workflows/deploy-prod-frontend.yml) · [React Router 설정](../../multi-module-project-front/prod-frontend/src/App.tsx)

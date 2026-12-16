# 고객센터 챗봇 API

POST /v1/chatbots/support/messages

요청: {"message":"교환 방법을 알려주세요", "mode":"GUIDE"}

StandardResponse의 data:
{"answer":"문서에 근거한 안내", "kind":"GUIDE", "products":[], "sources":["공개 문서 제목"]}

안내 원문은 기존 `knowledge/guides/shopping-guide.txt`를 사용한다. Nova 모델에는 검색 결과 번호에 맞는 인용 생성을 명시하고, 실제 인용이 없으면 생성 답변을 공개하지 않는다. 빈 안내 응답은 문서 미검색뿐 아니라 인용 미생성으로도 발생할 수 있으므로 응답만으로 문서 누락을 단정하지 않는다. 인용이 없었던 요청은 Lambda의 `고객센터 답변 인용 없음` 로그에서 KB·모델 설정을 확인한다.

`scripts/deploy-chatbot.ps1 -DeployEnv dev -VerifyOnly`는 기존 가이드 업로드·ingestion·검색·실제 API 검증을 수행한다. 프롬프트 변경은 일반 배포가 필요하다. 배포 검증에는 `로그인은 어떻게 하나요?`를 포함한 세 가지 질문으로 로그인 절차와 출처를 확인하며 HTTP 200만으로 성공을 판단하지 않는다.

고객센터는 안내 Knowledge Base와 RetrieveAndGenerate를 사용한다. CATALOG/AUTO를 보내도 GUIDE로 제한한다. shopping ID는 지원하지 않는다. 상품 검색은 [CommerceCatalog 전용 GET API](../../commerce-catalog/docs/catalog-vector-search-design.md)로 분리했다. 개인 주문/결제 상태 조회와 이전 질문을 참조하는 서버 대화 세션은 제공하지 않는다. 프론트의 대화 기록은 사용자별 sessionStorage에 보관한다.

고객센터에 직접 상품 검색·추천·코디를 요청하면 안내 KB를 호출하지 않고 미야오봇2 상단 드롭다운의 ‘미야오 봇 · 상품 추천’을 선택하도록 안내한다. 응답 kind는 GUIDE이며 products와 sources는 빈 목록이다. 예를 들어 ‘20대 남성 OOTD 룩을 하나 추천해줘’는 이 안내를 반환하고, ‘로그인 하는 방법 알려줘’나 ‘상품 추천 기능 사용 방법 알려줘’는 기존 안내 KB를 사용한다. 분기는 ChatbotSupportIntentPolicy의 문구 규칙을 사용하며 모델을 통한 자동 분류는 하지 않는다.

질문은 공백 제외 1~1000자다. 문서 근거 없는 생성 답변은 반환하지 않는다. 내부 S3 URI는 응답에 노출하지 않는다. 입력 오류는 400, AWS 호출 실패는 내부 정보를 감춘 오류 응답이다.

## 상품 색인 파이프라인

기존 상품 Outbox → CommerceCatalog 저장 → DynamoDB Stream → PublishChatbotCatalogIndexHandler
→ SQS FIFO → ConsumeChatbotCatalogIndexHandler → 현재 공개 카탈로그 확인
→ S3 commerce-catalog/*.txt + *.txt.metadata.json → 주기적 ingestion → 상품 KB / S3 Vectors.

상품명 전용 TITLE 문서와 설명·카테고리·태그를 포함한 RECOMMENDATION 문서를 분리한다. catalogId/sourceType/category/status/tags/colors/sizes/documentType을 메타데이터로 저장한다. 비공개·삭제 상품은 S3 문서를 삭제하고 다음 ingestion에서 벡터가 제거된다. 상품 검색 API도 현재 상태를 재검증한다. 상품 KB·상품 문서 버킷·벡터 인덱스·데이터 소스는 독립 스택 `chatbot-commerce-catalog-{환경}`이 관리하고, 색인 worker와 안내 KB는 기존 chatbot 스택이 관리한다.

## 배포 및 최초 색인

상품 KB를 배포하면 같은 환경의 CommerceCatalog 스택 출력 `CommerceCatalogTableName`에서 테이블을 찾는다. 공개 상품의 최신 이름과 TITLE 원문·메타데이터를 대조해 누락 또는 변경분을 S3에 반영한 뒤 Bedrock을 동기화한다. 별도 스택 이름은 `-CommerceCatalogStackName`으로 전달한다. 최초 설치에서 기본 카탈로그 스택이 아직 없다면 스택을 만든 뒤 KB 배포를 다시 실행한다.

1. 상품 KB가 없는 환경은 `./scripts/deploy-chatbot-commerce-catalog-kb.ps1 -DeployEnv dev`로 `memeowhub-chatbot-commerce-catalog-dev` 스택과 같은 이름의 상품 KB를 준비한다. Claude 호출은 필요 없으며 Titan 임베딩 권한을 사용한다. 기존 상품 문서는 최초 생성 시 기존 chatbot 문서 버킷에서 복사한다. 로컬 문서는 `-CommerceCatalogDocumentsDirectory`로 지정한다. 원문과 `*.metadata.json`에 TITLE/RECOMMENDATION 등 기존 색인 계약이 필요하다. 스택 삭제 후 KB와 연관 리소스 6개가 모두 Retain으로 남아 있으면, 동일 대상 스택의 삭제 이력·소유권을 확인한 뒤 Import만 포함한 변경 집합으로 스택을 복구한다. 리소스를 재생성하지 않으며 부분 보존·다른 활성 소유 스택·권한 오류는 중단한다. [복구 절차](../../scripts/chatbot-commerce-catalog-kb/README.md)를 참고한다.
2. `./scripts/deploy-commerce-catalog.ps1 -DeployEnv dev -CheckOnly`로 기존 상품 KB와 인증 스택 연결을 읽기 전용으로 확인한다. 기본 검색 연결은 같은 환경 이름의 기존 KB를 먼저 찾아 재사용하며 소유권이나 KB 스택을 변경하지 않는다. `-CheckOnly`를 제거하면 두 검색 Lambda·라우트를 배포하고, 기존 KB가 없을 때만 준비 스크립트를 호출한다. KB를 직접 지정하려면 `-CommerceCatalogKnowledgeBaseId <KB-ID>`를 사용한다. 기존 KB 재사용 경로는 원문 업로드·ingestion을 생략하므로 문서 변경은 별도 색인 작업으로 반영한다.
3. `./scripts/deploy-chatbot.ps1 -DeployEnv dev`로 안내 챗봇과 색인 worker를 배포한다. 이 스크립트 역시 상품 KB를 먼저 준비하고 CommerceCatalogKnowledgeBaseId/CommerceCatalogDataSourceId/CommerceCatalogDocumentBucket 출력을 템플릿에 전달한다. 상품 KB만 준비하려면 `-CommerceCatalogKbOnly`를 사용한다. Sonnet 5 접근 승인 실패는 상품 KB 준비와 분리되지만 안내 챗봇 전체 배포는 차단한다.
4. 워커 배포에 `-ReindexCommerceCatalog`를 추가하면 기존 상품을 색인 큐에 보낸다. 이미 배포한 워커에는 `python chatbot/scripts/bootstrap-index.py --stack <chatbot-stack-name> --catalog-table <catalog-table-name> --region ap-northeast-2 --catalog-only`로 직접 등록할 수 있다. 워커는 공개 상품의 TITLE과 RECOMMENDATION 원문을 S3에 만들고, 동기화 작업이 두 문서를 벡터 인덱스에 반영한다.
5. 큐/DLQ 및 ingestion COMPLETE를 확인한다.
6. 상품 KB 출력 CommerceCatalogKnowledgeBaseId를 catalog 스택에 전달해 검색을 활성화한다. [상세 배포 순서](../../commerce-catalog/docs/catalog-vector-search-design.md)를 따른다.
7. 고객센터 GUIDE, 검색 필터·커서, 상세 페이지 이동을 실제 AWS에서 확인한다.

S3 원문과 Vector 저장소의 Retain 정책을 확인하고 기존 데이터의 보존 여부를 별도로 결정한다. 템플릿 구문 검사와 단위 테스트만으로 실제 모델 접근·ingestion·호출 성공을 보장하지 않는다.

scripts/deploy-chatbot.ps1은 기존 배포 진입점이며 ValidateOnly/PreflightOnly/ResolveModelOnly/CommerceCatalogKbOnly 옵션을 제공한다. 상품 KB 스택을 변경하려면 두 배포 스크립트에 `-CommerceCatalogKbStackName`을 지정한다. 모델 ID/ARN, artifact 버킷과 stream, AllowedOrigins, catalog 테이블 이름은 실제 환경에 맞게 지정한다. 코드 변경 시 DeploymentNonce도 갱신하여 Version/live alias에 반영한다.

상품 KB를 콘솔에서 수동 삭제한 경우 상품 KB 배포 스크립트는 실제 존재 여부를 확인하고, 삭제된 KB·데이터 소스만 새 logical ID로 복구한다. KB 복구 시 기존 벡터와 섞이지 않도록 새 인덱스를 사용하고 S3 원문을 다시 색인한다. 이전 벡터 인덱스는 Retain으로 남으므로 저장 비용이 지속될 수 있다. 복구 후에는 카탈로그를 다시 배포해야 검색 Lambda의 KB ID와 IAM 권한도 새 ID로 갱신된다. 다른 스택이 같은 이름의 KB를 관리하는 경우 자동 삭제·이관하지 않고 중단한다.

`-PreflightOnly`는 템플릿 검증 후 스택 상태와 기존 역할·문서 버킷·벡터 저장소·KB·데이터 소스, 로그 조회 권한을 읽기 요청으로 검사한다. 복구가 필요한 상태에서는 변경 없이 원인을 출력한다. 이 검사는 전체 AWS 생성 권한이나 CloudFormation 실행 역할의 권한까지 보장하지 않는다. AccessDenied를 리소스 미존재로 처리하지 않는다.

로그 조회가 거부되면 `infra/cfn/gitaction/cfn.yml`의 배포 IAM 정책 변경을 먼저 적용해야 한다. `logs:DescribeLogGroups`는 별도 `Resource: "*"` 문장으로 허용하고 로그 생성·삭제·태그 권한은 기존 ARN 범위를 유지한다. 실행 역할을 사용하는 스택은 그 역할의 권한도 확인한다. 로컬 템플릿 수정만으로 AWS 권한은 변경되지 않는다.

일반 실행은 빌드 전에 `chatbot/scripts/prepare-deployment.py`를 호출한다. 진행 중인 롤백·정리 작업을 기다리고, UPDATE_ROLLBACK_FAILED는 리소스를 건너뛰지 않고 한 번 재개한다. 실패한 롤백이 다시 실패하거나 ROLLBACK_COMPLETE 상태이면 자동 삭제하지 않고 중단한다.

이름이 남아 있는 역할·문서 버킷·벡터 버킷·인덱스·KB·사용 가능한 데이터 소스는 소유 스택을 확인한 후 resource import로 연결한다. 다른 스택의 리소스는 가져오지 않는다. import 변경 세트에 예상한 Import 이외의 변경이 있으면 실행하지 않는다. 기존 템플릿과 파라미터를 보존하며 기존 역할은 실제 신뢰 정책과 정책 설정을 복사한다. KB는 역할·벡터 인덱스·임베딩 모델과 차원도 대조한다.

기존 데이터 소스가 DELETE_UNSUCCESSFUL이면 삭제하지 않고 `commerce-catalog-documents-managed`처럼 별도 이름을 사용한다. 이후 재배포는 현재 스택이 관리하는 데이터 소스의 실제 이름과 ID를 유지한다. 실행용 템플릿과 import 변경안은 `build/chatbot-deploy/` 아래에 저장하며 원본 YAML은 실행 중 덮어쓰지 않는다. 이 준비 과정에는 Python과 PyYAML이 필요하다. 다른 Python을 쓰려면 `-PythonExecutable`을 지정한다.

IAM 정책은 스크립트가 자동으로 수정하지 않는다. 배포자에게 logs:DescribeLogGroups뿐 아니라 챗봇 역할 범위의 iam:UpdateRole 등 생성·갱신 권한이 있어야 한다. `infra/cfn/gitaction/cfn.yml`에 해당 권한을 반영했다. 배포 실패 시 이번 실행 시점 이후의 실패 이벤트만 출력한다.

사전 검증: `./scripts/deploy-chatbot.ps1 -DeployEnv dev -PreflightOnly` (필요하면 `-Profile`과 `-StackName` 지정). 로컬 검증: `./chatbot/scripts/test-deployment-state.ps1`, `python -m unittest discover -s chatbot/scripts -p test_prepare_deployment.py`.


수동 배포 스크립트에서 사용되지 않던 MinimumScore 옵션은 제거했다. 상품 검색 점수와 자카드 임계값은 deploy-commerce-catalog.ps1에서 지정한다. 챗봇 배포 후에는 출력된 상품 KB ID로 카탈로그 검색을 연결하고, TITLE/RECOMMENDATION 문서를 재색인해야 한다. -ValidateOnly는 템플릿 검증만 수행한다.

## 고객센터 생성 모델과 운영 확인

수동 배포의 기본 생성 모델은 `global.anthropic.claude-sonnet-5-5`이다. 서울 리전에서 Global 시스템 추론 프로파일을 사용하므로 다른 리전에서 추론이 처리될 수 있다. Sonnet 5.5에는 지원하지 않는 `thinking: disabled`를 전달하지 않는다. 다른 모델로 자동 대체하지 않는다. 모델을 변경할 때는 `-GenerationModelId`를 명시하며 ARN은 AWS 조회로 검증한다. 모델 이용 상태 조회가 AVAILABLE이어도 실제 호출 권한이 보장되지는 않는다.

이전 환경 점검 당시 배포 스크립트 기본값과 실제 Lambda가 Sonnet 4.5를 사용했고, 해당 모델의 Marketplace 구독 권한 오류가 기록되었다. 이전에 사용자가 Sonnet 5를 활성화한 것과 현재 Sonnet 4.5 호출의 구독 상태는 구분해야 한다.

고객센터 실행 역할에는 추론 프로파일의 bedrock:GetInferenceProfile 및 대상 모델의 bedrock:InvokeModel 권한이 필요하다. RetrieveAndGenerate에는 오케스트레이션과 답변 생성 양쪽의 사용자 정의 프롬프트를 전달한다. 내부 AWS 실패는 Lambda 로그에 원인과 함께 기록하고 사용자 응답에는 노출하지 않는다. 승인된 배포 사용자 로그 조회는 /aws/lambda/*-chatbot-* 범위의 DescribeLogStreams, GetLogEvents, FilterLogEvents로 제한한다.

배포 스크립트는 스택 갱신 후 서로 다른 로그인 질문 두 건을 실제 API로 전송하고 답변과 문서 출처를 확인한다. 어느 호출이든 실패하면 스크립트도 실패로 종료한다. 스택이 UPDATE_COMPLETE여도 모델 사용 가능 여부는 별도로 확인해야 한다.

### Sonnet 5 계정 접근 오류 확인

운영 도메인의 `v1/chatbots`는 `memeowhub-chatbot-dev` API에 연결되어 있다. 실행 중인 `message-chatbot-adapters-dev:live` 버전 5는 서울 리전의 `anthropic.claude-sonnet-5`를 사용한다. CloudWatch 로그에는 BedrockRuntime 403 `not available for this account`가 기록되었고, 상위 BedrockAgentRuntime은 ValidationException 400을 반환했다. 모델 상태 조회의 authorizationStatus는 AUTHORIZED, entitlementAvailability·regionAvailability·agreementAvailability.status는 AVAILABLE이었다. 이 상태만으로 계정의 실제 호출 가능 여부를 확정하면 안 된다.

같은 모델로 기존 스택을 재배포할 때는 준비·빌드·업로드 전에 현재 API의 답변과 출처를 검증한다. 일반 배포는 모델 상태 실패 또는 실제 생성 실패 시 중단하며 생성 검증을 자동으로 생략하지 않는다. 인프라만 준비하는 경우 `-InfrastructureOnly`를 명시한다.

실행 역할의 inline 정책에는 해당 모델 ARN에 대한 bedrock:InvokeModel, 안내 KB의 bedrock:Retrieve, bedrock:RetrieveAndGenerate가 허용되어 있다. 표준 BedrockAgentRuntimeClient를 사용하며 endpointOverride는 없다. GetFoundationModel은 해당 리전에서 ACTIVE, ON_DEMAND·INFERENCE_PROFILE 지원을 반환했다. 이는 실제 계정 호출 성공이나 할당량을 보장하지 않는다.

현재 조회 사용자 memeowhub-admin은 bedrock:GetUseCaseForModelAccess 및 servicequotas:ListServiceQuotas 권한이 없어 FTU 양식 원문과 적용 TPM은 확인하지 못했다. 미조회 결과를 FTU 미완료 또는 TPM=0으로 판정하지 않는다. 추가 조회에 필요한 읽기 전용 정책은 [model-access-diagnostics-policy.json](model-access-diagnostics-policy.json)에 준비했다. 할당량 목록 조회는 Bedrock 외 서비스에도 적용되며 서울 리전으로 제한했다.

사용자 승인 후 진단 권한을 추가하려 했으나 PutUserPolicy는 사용자 inline 정책 1536바이트 한도 초과로 실패했다. 별도 관리형 정책 `arn:aws:iam::436803597756:policy/ChatbotModelAccessDiagnosticsReadOnly` 생성은 성공했지만 AttachUserPolicy 권한이 없어 사용자에게 연결하지 못했다. 권한 있는 관리자가 아래 명령으로 연결한 뒤 조회를 재실행해야 한다. 계약·모델·할당량은 변경하지 않았다.

```powershell
aws iam attach-user-policy --user-name memeowhub-admin --policy-arn arn:aws:iam::436803597756:policy/ChatbotModelAccessDiagnosticsReadOnly
aws bedrock get-use-case-for-model-access --region ap-northeast-2 --profile memeowhub-admin
aws service-quotas list-service-quotas --service-code bedrock --region ap-northeast-2 --profile memeowhub-admin
aws service-quotas list-aws-default-service-quotas --service-code bedrock --region ap-northeast-2 --profile memeowhub-admin
```

FTU 조회 결과에는 제출 양식이 포함될 수 있으므로 원문을 로그·보고서에 저장하지 않는다.

모델·엔드포인트는 [Sonnet 5 공식 문서](https://docs.aws.amazon.com/bedrock/latest/userguide/model-card-anthropic-claude-sonnet-5.html), FTU와 계약 상태는 [모델 접근 공식 문서](https://docs.aws.amazon.com/bedrock/latest/userguide/model-access.html), 적용 할당량은 [runtime 할당량 공식 문서](https://docs.aws.amazon.com/bedrock/latest/userguide/quotas-runtime.html)를 기준으로 확인한다. Sonnet 5를 유지하므로 실제 계정 접근 제한 해제 전까지 고객센터 GUIDE 요청은 계속 실패할 수 있다.

배포 후 안내 문서 검색 검증은 배포 실행 주체의 `bedrock:Retrieve` 권한을 사용한다. `infra/cfn/gitaction/cfn.yml`의 관리자 사용자 정책과 GitHub 배포 역할에 이 권한을 포함한다. 스택 배포와 KB 동기화 성공 후 Retrieve 권한 오류가 발생하면 해당 IAM 템플릿을 관리하는 스택에 변경을 먼저 반영하고, 기존 리전·프로파일·스택 이름으로 `./scripts/deploy-chatbot.ps1 -DeployEnv dev -Region ap-northeast-2 -VerifyOnly`를 실행한다. 챗봇 스택 재배포는 필요하지 않다.


## 배포 후 안내 KB 검증

`deploy-chatbot.ps1`은 스택 생성·업데이트 후 안내 문서의 준비 상태까지 확인한다.

1. `chatbot/knowledge/guides/*.txt`와 대응하는 `.txt.metadata.json`의 title을 검증한다.
2. 실제 스택의 DocumentBucket 아래 `guides/`에 원문·메타데이터를 함께 업로드한다. 기존 문서를 삭제하지 않는다.
3. 안내 KB의 새 ingestion 작업을 시작하고 COMPLETE를 기다린다. 기존 작업과 경합하면 기존 작업을 기다린 뒤 이번 업로드용 작업을 새로 시작한다. 일부 문서 실패·시간 초과도 실패로 처리한다.
4. 안내 KB에서 로그인 문서와 title 출처가 검색되는지 확인한 후, 실제 고객센터 API에 로그인 질문 두 건을 보낸다. 근거 없는 200 응답을 성공으로 처리하지 않는다.
5. 실패한 단계와 응답을 출력한다. 출처가 없는 응답을 Anthropic 사용 목적 미제출로 단정하지 않는다.

스택 배포는 성공했고 후속 검증만 실패했다면 빌드·업로드·스택 재배포 없이 다음을 실행한다. 이 옵션은 안내 문서를 업로드하고 안내 KB 동기화를 수행한다.

```powershell
./scripts/deploy-chatbot.ps1 -DeployEnv dev -VerifyOnly
```

동기화 대기 한도는 `-GuideSyncTimeoutSeconds 900`으로 조정할 수 있다(기본 600초). Profile·Region·StackName은 일반 배포와 동일하게 지정한다. ValidateOnly·PreflightOnly·ResolveModelOnly·VerifyOnly는 동시에 지정하지 않는다.

배포 실행 계정에는 기존 배포 권한에 더해 안내 문서 S3 PutObject, bedrock:ListIngestionJobs/StartIngestionJob/GetIngestionJob/Retrieve 권한이 필요하다. Lambda의 모델 호출 권한과 배포 계정의 동기화·검색 권한은 구분한다.

로컬 회귀 검증: `powershell.exe -NoProfile -File chatbot/scripts/test-post-deploy.ps1` (AWS·HTTP 실제 호출 없음).

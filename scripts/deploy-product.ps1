Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

# Product deployment: API/CRUD/Query + outbox stream/consumer + sale Scheduler handlers.
$region = "ap-northeast-2"
$profile = "memeowhub-admin"
$artifactBucket = "maven-meme-commerce-apne2"
$mavenRepo = "s3://$artifactBucket/snapshots/maven"
$libVersion = "1.0.0-SNAPSHOT"
$deployEnv = "dev"
$stackName = "memeowhub-product-$deployEnv"
$template = "infra/cfn/product/product.yml"
$scope = "manual/$(git rev-parse --short HEAD)-sale-schedule"
$createProductVersionNonce = "manual-users-table-$(Get-Date -Format 'yyyyMMddHHmmss')"

# Required by AWS CLI v2 on Windows when the CFN template contains Korean text.
$env:AWS_CLI_FILE_ENCODING = "UTF-8"

function Assert-LastExit([string]$message) {
  if ($LASTEXITCODE -ne 0) { throw $message }
}

function Assert-Value([string]$name, [string]$value) {
  if ([string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "$name is empty or missing."
  }
}

function Get-ShadowJar([string]$moduleDir) {
  $jar = Get-ChildItem "$moduleDir/build/libs/*-all.jar" -File |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
  if ($null -eq $jar) { throw "Fat JAR not found: $moduleDir/build/libs" }
  return $jar.FullName
}

function Assert-HandlerClass([string]$jarPath, [string]$classPath) {
  $classFound = & jar tf $jarPath | Where-Object { $_ -eq $classPath } | Select-Object -First 1
  if ($null -eq $classFound) { throw "Handler class not found in artifact: $classPath" }
}

function Get-StackOutput([string]$stack, [string]$outputKey) {
  $value = aws cloudformation describe-stacks `
    --stack-name $stack --region $region --profile $profile `
    --query "Stacks[0].Outputs[?OutputKey=='$outputKey'].OutputValue | [0]" --output text
  Assert-LastExit "Failed to read $outputKey from $stack."
  Assert-Value $outputKey $value
  return $value
}

# 1) Export the selected profile into Gradle's AWS credential environment.
$credentials = aws configure export-credentials --profile $profile --format process | ConvertFrom-Json
Assert-LastExit "Failed to export AWS credentials."
$env:AWS_ACCESS_KEY_ID = $credentials.AccessKeyId
$env:AWS_SECRET_ACCESS_KEY = $credentials.SecretAccessKey
$env:AWS_SESSION_TOKEN = $credentials.SessionToken
$env:AWS_REGION = $region
aws sts get-caller-identity --region $region --profile $profile
Assert-LastExit "AWS profile validation failed."

# 2) Publish Product libraries used by the adapter shadow JARs.
$productModules = @(
  ":product:contract:product-contract", ":product:domain:product-domain", ":product:api:product-api",
  ":product:port:product-port", ":product:port:product-crud-port", ":product:port:product-query-port",
  ":product:port:product-export", ":product:port:product-stream-event-port", ":product:port:product-consumer-event-port",
  ":product:app:product-app", ":product:app:product-crud-app", ":product:app:product-query-app",
  ":product:app:product-stream-event-app", ":product:app:product-consumer-event-app",
  ":product:infra:product-infra", ":product:infra:product-crud-infra", ":product:infra:product-query-infra",
  ":product:infra:product-ddb", ":product:infra:product-export-infra", ":product:infra:product-stream-event-infra",
  ":product:infra:product-consumer-event-infra", ":product:wiring:product-wiring",
  ":product:wiring:product-crud-wiring", ":product:wiring:product-query-wiring",
  ":product:wiring:product-query-infra-wiring", ":product:wiring:product-export-wiring",
  ":product:wiring:product-stream-event-wiring", ":product:wiring:product-consumer-event-wiring"
)
$publishTasks = $productModules | ForEach-Object { "${_}:publish" }
& .\gradlew.bat @publishTasks "-PmavenRepoUrl=$mavenRepo" "-PlibVersion=$libVersion" `
  -x test -x javadoc --parallel --max-workers=4
Assert-LastExit "Product library Maven publish failed."

# 3) Verify the sale-window PATCH path and stale/duplicate schedule-message guards.
& .\gradlew.bat `
  :product:app:product-crud-app:compileJava `
  :product:infra:product-crud-infra:compileJava `
  :product:adapters:lambda-product-stream-event:compileJava `
  :product:adapters:lambda-product-consumer-event:test `
  -x javadoc
Assert-LastExit "Product sale scheduling verification failed."

# 4) Build all five deployment artifacts. Scheduler handlers live in the existing stream/consumer artifacts.
& .\gradlew.bat `
  :product:adapters:lambda-product-adapters:shadowJar `
  :product:adapters:lambda-product-crud:shadowJar `
  :product:adapters:lambda-product-query:shadowJar `
  :product:adapters:lambda-product-stream-event:shadowJar `
  :product:adapters:lambda-product-consumer-event:shadowJar `
  -x test -x javadoc
Assert-LastExit "Product adapter shadowJar build failed."

$artifacts = @(
  @{ Name = "lambda-product-adapters"; ModuleDir = "product/adapters/lambda"; Parameter = "ArtifactKey"; Handler = "com/memecommerce/product/adapters/lambda/HealthCheckProductHandler.class" },
  @{ Name = "lambda-product-crud"; ModuleDir = "product/adapters/lambda-crud"; Parameter = "CrudArtifactKey"; Handler = "com/memecommerce/product/adapter/lambda/crud/PatchProductHandler.class" },
  @{ Name = "lambda-product-query"; ModuleDir = "product/adapters/lambda-query"; Parameter = "QueryArtifactKey"; Handler = "com/memecommerce/product/adapters/lambda/query/GetProductSummaryPageHandler.class" },
  @{ Name = "lambda-product-stream-event"; ModuleDir = "product/adapters/lambda-stream-event"; Parameter = "StreamEventArtifactKey"; Handler = "com/memecommerce/product/lambda/stream/event/ProductSaleScheduleRegistrationHandler.class" },
  @{ Name = "lambda-product-consumer-event"; ModuleDir = "product/adapters/lambda-consumer-event"; Parameter = "ConsumerEventArtifactKey"; Handler = "com/memecommerce/product/adapters/lambda/consumer/event/ProductSaleScheduleConsumerHandler.class" }
)

# 5) Upload and verify all five artifacts.
$artifactKeys = @{}
foreach ($artifact in $artifacts) {
  $jarPath = Get-ShadowJar $artifact.ModuleDir
  Assert-HandlerClass $jarPath $artifact.Handler
  $key = "snapshots/lambda/$($artifact.Name)/$scope/$($artifact.Name).jar"
  aws s3 cp $jarPath "s3://$artifactBucket/$key" --region $region --profile $profile
  Assert-LastExit "Artifact upload failed: $($artifact.Name)"
  aws s3api head-object --bucket $artifactBucket --key $key --region $region --profile $profile `
    --query "{Key:Key,Size:ContentLength}" --output table
  Assert-LastExit "Artifact verification failed: $($artifact.Name)"
  $artifactKeys[$artifact.Parameter] = $key
}

# 6) Resolve stack dependencies and validate the CFN template.
$notificationStack = "memeowhub-notification-$deployEnv"
$authStack = "memeowhub-auth-$deployEnv"
$notificationTable = Get-StackOutput $notificationStack "NotificationTableName"
$notificationOutboxQueueUrl = Get-StackOutput $notificationStack "NotificationOutboxQueueUrl"
$cognitoClientId = Get-StackOutput $authStack "UserPoolClientId"
$cognitoUserPoolId = Get-StackOutput $authStack "UserPoolId"

aws cloudformation validate-template --template-body "file://$template" --region $region --profile $profile | Out-Null
Assert-LastExit "CloudFormation template validation failed."

# 7) Deploy queues, Scheduler role, both Scheduler Lambdas, and their event source mappings.
aws cloudformation deploy `
  --stack-name $stackName --template-file $template --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset --region $region --profile $profile `
  --parameter-overrides `
    DeployEnv="$deployEnv" ArtifactBucket="$artifactBucket" `
    ArtifactKey="$($artifactKeys['ArtifactKey'])" CrudArtifactKey="$($artifactKeys['CrudArtifactKey'])" `
    QueryArtifactKey="$($artifactKeys['QueryArtifactKey'])" StreamEventArtifactKey="$($artifactKeys['StreamEventArtifactKey'])" `
    ConsumerEventArtifactKey="$($artifactKeys['ConsumerEventArtifactKey'])" `
    Runtime="java17" MemorySize="1024" Timeout="30" `
    CognitoClientId="$cognitoClientId" CognitoUserPoolId="$cognitoUserPoolId" `
    ApiName="api-product" CorsAllowedOrigin="https://memeowhub.com" `
    ApiCustomDomainName="api.prod.memeowhub.com" CreateCustomDomainMapping="true" `
    ProductsTableName="memeowhub-products-$deployEnv" ProductOutboxTableName="memeowhub-products-outbox" `
    InventoryTableName="memeowhub-inventories-$deployEnv" UsersTableName="memeowhub-users-$deployEnv" `
    CreateProductVersionNonce="$createProductVersionNonce" `
    CommerceCatalogOutboxTableName="memeowhub-catalog-outbox-$deployEnv" `
    NotificationTableName="$notificationTable" NotificationOutboxTableName="memeowhub-notifications-outbox" `
    NotificationOutboxQueueUrl="$notificationOutboxQueueUrl" CommerceMetricTableName="memeowhub-commerce-metric-prod" `
    FileOutboxTableName="memeowhub-files-outbox-$deployEnv" FileTableName="memeowhub-files-$deployEnv" `
    PrivateBucketName="memeowhub-file-private-$deployEnv" PublicBucketName="memeowhub-file-public-$deployEnv"
Assert-LastExit "Product CloudFormation deployment failed."

# 8) Verify the deployed Scheduler resources and input sources.
aws cloudformation describe-stacks --stack-name $stackName --region $region --profile $profile `
  --query "Stacks[0].{Status:StackStatus,StreamArtifact:Parameters[?ParameterKey=='StreamEventArtifactKey'].ParameterValue|[0],ConsumerArtifact:Parameters[?ParameterKey=='ConsumerEventArtifactKey'].ParameterValue|[0]}" --output table
Assert-LastExit "Failed to verify Product stack status."

aws cloudformation describe-stack-resources --stack-name $stackName --region $region --profile $profile `
  --query "StackResources[?LogicalResourceId=='ProductSaleScheduleRegistrationFn' || LogicalResourceId=='ProductSaleScheduleConsumeFn' || LogicalResourceId=='ProductSaleScheduleRegistrationEventSourceMapping' || LogicalResourceId=='ProductSaleScheduleConsumeEventSourceMapping'].[LogicalResourceId,ResourceStatus,PhysicalResourceId]" --output table
Assert-LastExit "Failed to verify Product Scheduler resources."

aws lambda list-event-source-mappings --function-name "product-sale-schedule-registration-$deployEnv" --region $region --profile $profile `
  --query "EventSourceMappings[].{State:State,Source:EventSourceArn}" --output table
aws lambda list-event-source-mappings --function-name "product-sale-schedule-consumer-$deployEnv" --region $region --profile $profile `
  --query "EventSourceMappings[].{State:State,Source:EventSourceArn,PartialFailure:FunctionResponseTypes}" --output table
Assert-LastExit "Failed to verify Product Scheduler event source mappings."

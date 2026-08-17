Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"
$artifactKey = "snapshots/lambda/lambda-meme-adapters/$scope/lambda-meme-adapters.jar"
$templatePath = Join-Path $env:TEMP "meme-$deployEnv-cfn.yml"

# 일부 Windows 환경에서 AWS CLI가 비-ASCII 템플릿 문자를 해석하지 못한다.
# 리소스 식별자는 ASCII이므로 주석/설명만 ASCII 임시본으로 정규화해 배포한다.
$templateBody = Get-Content -LiteralPath "infra/cfn/meme/meme.yml" -Raw
$templateBody = [regex]::Replace($templateBody, '[^\x00-\x7F]', '?')
Set-Content -LiteralPath $templatePath -Value $templateBody -Encoding ascii

function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks --stack-name $StackName --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" --output text --region $region
  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

$cognitoClientId = Get-StackOutput "memeowhub-auth-$deployEnv" "UserPoolClientId"
$cognitoUserPoolId = Get-StackOutput "memeowhub-auth-$deployEnv" "UserPoolId"
$usersTableName = "memeowhub-users-$deployEnv"

& .\gradlew.bat :meme:adapters:lambda:shadowJar -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Meme Lambda shadow JAR build failed" }

$jar = Get-ChildItem "meme\adapters\lambda\build\libs\*-all.jar" | Select-Object -First 1 -ExpandProperty FullName
if ([string]::IsNullOrWhiteSpace($jar)) { throw "Meme shadow JAR was not found" }

aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme JAR upload failed" }

aws s3api head-object --bucket $artifactBucket --key $artifactKey --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme artifact verification failed" }

aws cloudformation validate-template --template-body "file://$templatePath" --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme CloudFormation template validation failed" }

aws cloudformation deploy `
  --stack-name "memeowhub-meme-$deployEnv" `
  --template-file $templatePath `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$artifactKey `
    CognitoClientId=$cognitoClientId `
    CognitoUserPoolId=$cognitoUserPoolId `
    UsersTableName=$usersTableName

if ($LASTEXITCODE -ne 0) { throw "Meme CloudFormation deploy failed" }

# CloudFormation 완료 후, 로컬/개발 확인용 Meme seed 10건을 생성한다.
# 고정 ID에 attribute_not_exists 조건을 적용해 기존 운영 데이터를 덮어쓰지 않는다.
$memeTableName = Get-StackOutput "memeowhub-meme-$deployEnv" "MemeTableName"
$seededAt = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()

foreach ($number in 1..10) {
  $seedId = "seed-meme-{0:D2}" -f $number
  $seedItem = @{
    id                  = @{ S = $seedId }
    ver                 = @{ N = "1" }
    name                = @{ S = "Seed Meme $number" }
    description         = @{ S = "Commerce meme seed data $number" }
    highlight           = @{ BOOL = ($number -eq 1) }
    status              = @{ S = "ACTIVE" }
    allowDerivative     = @{ BOOL = $true }
    allowCommercialUse  = @{ BOOL = $false }
    createdAt           = @{ N = "$($seededAt + $number)" }
    updatedAt           = @{ N = "$($seededAt + $number)" }
    isDeleted           = @{ BOOL = $false }
  } | ConvertTo-Json -Compress

  $putResult = & aws dynamodb put-item `
    --table-name $memeTableName `
    --item $seedItem `
    --condition-expression "attribute_not_exists(#id)" `
    --expression-attribute-names '{"#id":"id"}' `
    --region $region 2>&1

  if ($LASTEXITCODE -eq 0) {
    Write-Host "Created meme seed: $seedId"
    continue
  }

  if ($putResult -match "ConditionalCheckFailedException") {
    Write-Host "Skipped existing meme seed: $seedId"
    continue
  }

  throw "Meme seed creation failed for ${seedId}: $putResult"
}

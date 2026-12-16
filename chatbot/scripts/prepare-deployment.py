"""Prepare a repeatable chatbot deployment without deleting retained resources."""
import argparse
import copy
import json
import os
import pathlib
import re
import subprocess
import sys
import time
import uuid

try:
    import yaml
except ImportError:
    raise SystemExit("PyYAML is required: python -m pip install PyYAML")

STABLE = {"CREATE_COMPLETE", "UPDATE_COMPLETE", "UPDATE_ROLLBACK_COMPLETE", "IMPORT_COMPLETE", "IMPORT_ROLLBACK_COMPLETE"}


def decode(value):
    try:
        return value.decode("utf-8")
    except UnicodeDecodeError:
        return value.decode("cp949")


def cfn_properties(value):
    """Convert Bedrock API configuration keys to CloudFormation property names."""
    if isinstance(value, dict):
        return {key[0].upper() + key[1:]: cfn_properties(item) for key, item in value.items()}
    if isinstance(value, list):
        return [cfn_properties(item) for item in value]
    return value


class Aws:
    def __init__(self, args):
        self.base = ["aws", "--region", args.region, "--no-cli-pager", "--output", "json"]
        if args.profile:
            self.base += ["--profile", args.profile]

    def __call__(self, *command, missing=None):
        result = subprocess.run(self.base + list(command), capture_output=True,
                                env={**os.environ, "AWS_CLI_FILE_ENCODING": "UTF-8"})
        stdout, stderr = decode(result.stdout), decode(result.stderr)
        if result.returncode:
            if missing and re.search(missing, stderr):
                return None
            raise RuntimeError(f"{' '.join(command[:2])}: {stderr.strip()}")
        return json.loads(stdout) if stdout.strip() else {}


def wait_stack(aws, name, check=False):
    resumed = False
    deadline = time.monotonic() + 900
    while True:
        found = aws("cloudformation", "describe-stacks", "--stack-name", name,
                    missing=r"\(ValidationError\)[\s\S]*Stack with id [\s\S]* does not exist")
        if found is None:
            return None
        stack = found["Stacks"][0]
        status = stack["StackStatus"]
        if status in STABLE:
            return stack
        if check:
            raise RuntimeError(f"Stack is not ready: {status}")
        if status == "UPDATE_ROLLBACK_FAILED" and not resumed:
            aws("cloudformation", "continue-update-rollback", "--stack-name", name)
            resumed = True
        elif not status.endswith("IN_PROGRESS"):
            raise RuntimeError(f"Stack requires manual recovery: {status}; no resources were deleted or skipped")
        if time.monotonic() > deadline:
            raise RuntimeError(f"Timed out waiting for {status}")
        print(f"Waiting for stack: {status}", flush=True)
        time.sleep(10)


def prepare(args):
    aws = Aws(args)
    desired = yaml.safe_load(pathlib.Path(args.template).read_text(encoding="utf-8-sig"))
    stack = wait_stack(aws, args.stack, args.check)
    baseline, owned = {"AWSTemplateFormatVersion": "2010-09-09", "Resources": {}}, {}
    if stack:
        baseline = aws("cloudformation", "get-template", "--stack-name", args.stack)["TemplateBody"]
        if isinstance(baseline, str):
            baseline = yaml.safe_load(baseline)
        resources = aws("cloudformation", "list-stack-resources", "--stack-name", args.stack)["StackResourceSummaries"]
        owned = {item["LogicalResourceId"]: item["PhysicalResourceId"] for item in resources
                 if item.get("PhysicalResourceId") and item["ResourceStatus"] not in {"DELETE_COMPLETE", "DELETE_SKIPPED"}}
    identity = aws("sts", "get-caller-identity")
    account, partition = identity["Account"], identity["Arn"].split(":")[1]
    vector = owned.get("VectorBucket", f"arn:{partition}:s3vectors:{args.region}:{account}:bucket/chatbot-{args.region}-{args.env}")
    role = f"arn:{partition}:iam::{account}:role/memeowhub-chatbot-knowledge-role-{args.env}"
    additions, manifest = {}, []

    def adopt(logical, physical, identifier, definition=None):
        if logical in owned:
            if owned[logical] != physical:
                raise RuntimeError(f"Physical identity mismatch: {logical}")
            return
        owner = aws("cloudformation", "describe-stack-resources", "--physical-resource-id", physical,
                    missing=r"\(ValidationError\)[\s\S]*does not exist")
        if owner and any(item.get("StackId") != (stack or {}).get("StackId") for item in owner.get("StackResources", [])):
            raise RuntimeError(f"Resource belongs to another stack: {logical}")
        resource = copy.deepcopy(definition or desired["Resources"][logical])
        resource.update(DeletionPolicy="Retain", UpdateReplacePolicy="Retain")
        additions[logical] = resource
        manifest.append({"ResourceType": resource["Type"], "LogicalResourceId": logical, "ResourceIdentifier": identifier})

    print("Checking retained roles and storage", flush=True)
    for logical, suffix in (("KnowledgeRole", "knowledge"), ("ApiRole", "api-lambda"), ("IndexRole", "index-lambda")):
        if logical in owned:
            continue
        name = f"memeowhub-chatbot-{suffix}-role-{args.env}"
        found = aws("iam", "get-role", "--role-name", name, missing=r"\(NoSuchEntity\)")
        if found:
            current = found["Role"]
            props = {key: current[key] for key in ("RoleName", "Path", "AssumeRolePolicyDocument", "MaxSessionDuration")}
            props["Policies"] = []
            for policy in aws("iam", "list-role-policies", "--role-name", name)["PolicyNames"]:
                details = aws("iam", "get-role-policy", "--role-name", name, "--policy-name", policy)
                props["Policies"].append({"PolicyName": policy, "PolicyDocument": details["PolicyDocument"]})
            attached = aws("iam", "list-attached-role-policies", "--role-name", name)["AttachedPolicies"]
            if attached:
                props["ManagedPolicyArns"] = [item["PolicyArn"] for item in attached]
            if current.get("PermissionsBoundary"):
                props["PermissionsBoundary"] = current["PermissionsBoundary"]["PermissionsBoundaryArn"]
            adopt(logical, name, {"RoleName": name}, {"Type": "AWS::IAM::Role", "Properties": props})
    bucket = f"memeowhub-chatbot-{args.region}-{args.env}"
    if "DocumentBucket" not in owned and aws("s3api", "get-bucket-location", "--bucket", bucket, missing=r"\(NoSuchBucket\)") is not None:
        adopt("DocumentBucket", bucket, {"BucketName": bucket})
    if "VectorBucket" not in owned and aws("s3vectors", "get-vector-bucket", "--vector-bucket-arn", vector, missing=r"\(NotFoundException\)"):
        adopt("VectorBucket", vector, {"VectorBucketArn": vector})
    for logical, index in (("CommerceCatalogIndex", "commerce-catalog-v1"), ("GuideIndex", "guide-v1")):
        if logical not in desired["Resources"]:
            continue
        arn = vector + "/index/" + index
        if logical not in owned and aws("s3vectors", "get-index", "--index-arn", arn, missing=r"\(NotFoundException\)"):
            adopt(logical, arn, {"IndexArn": arn})

    summaries = aws("bedrock-agent", "list-knowledge-bases")["knowledgeBaseSummaries"]
    for prefix, kind, index in (("CommerceCatalog", "commerce-catalog", "commerce-catalog-v1"), ("Guide", "guide", "guide-v1")):
        if prefix + "KnowledgeBase" not in desired["Resources"]:
            continue
        matches = [item for item in summaries if item["name"] == f"chatbot-{kind}-{args.env}"]
        if len(matches) > 1:
            raise RuntimeError(f"Ambiguous knowledge base: {kind}")
        if not matches:
            continue
        kb_id = matches[0]["knowledgeBaseId"]
        kb = aws("bedrock-agent", "get-knowledge-base", "--knowledge-base-id", kb_id)["knowledgeBase"]
        config = kb["knowledgeBaseConfiguration"].get("vectorKnowledgeBaseConfiguration", {})
        dimensions = config.get("embeddingModelConfiguration", {}).get("bedrockEmbeddingModelConfiguration", {}).get("dimensions")
        if (kb["status"] != "ACTIVE" or kb["roleArn"] != role
                or kb.get("storageConfiguration", {}).get("s3VectorsConfiguration", {}).get("indexArn") != vector + "/index/" + index
                or not config.get("embeddingModelArn", "").endswith("/amazon.titan-embed-text-v2:0") or dimensions != 1024):
            raise RuntimeError(f"Existing KB configuration differs: {kind}")
        # 보존된 KB는 현재 설정으로 가져온다. 삭제된 역할은 이후 일반 배포에서 생성한다.
        kb_definition = copy.deepcopy(desired["Resources"][prefix + "KnowledgeBase"])
        kb_definition["Properties"].update(
            Name=kb["name"],
            RoleArn=kb["roleArn"],
            KnowledgeBaseConfiguration=cfn_properties(kb["knowledgeBaseConfiguration"]),
            StorageConfiguration=cfn_properties(kb["storageConfiguration"]),
        )
        if "description" in kb:
            kb_definition["Properties"]["Description"] = kb["description"]
        adopt(prefix + "KnowledgeBase", kb_id, {"KnowledgeBaseId": kb_id}, kb_definition)
        logical = prefix + "DataSource"
        if logical in owned:
            source_id = owned[logical].split("|")[-1]
            source = aws("bedrock-agent", "get-data-source", "--knowledge-base-id", kb_id, "--data-source-id", source_id)["dataSource"]
            desired["Resources"][logical]["Properties"]["Name"] = source["name"]
            continue
        sources = aws("bedrock-agent", "list-data-sources", "--knowledge-base-id", kb_id)["dataSourceSummaries"]
        names = {item["name"]: item for item in sources}
        name = desired["Resources"][logical]["Properties"]["Name"]
        if names.get(name, {}).get("status") == "DELETE_UNSUCCESSFUL":
            name += "-managed"
        source = names.get(name)
        if source and source["status"] != "AVAILABLE":
            raise RuntimeError(f"Data source is not ready: {name}")
        desired["Resources"][logical]["Properties"]["Name"] = name
        if source:
            data = aws("bedrock-agent", "get-data-source", "--knowledge-base-id", kb_id, "--data-source-id", source["dataSourceId"])["dataSource"]
            s3 = data.get("dataSourceConfiguration", {}).get("s3Configuration", {})
            source_bucket = owned.get("DocumentBucket", bucket)
            if s3.get("bucketArn") != f"arn:{partition}:s3:::{source_bucket}" or s3.get("inclusionPrefixes") != ["commerce-catalog/" if kind == "commerce-catalog" else "guides/"]:
                raise RuntimeError(f"Data source location differs: {name}")
            adopt(logical, kb_id + "|" + source["dataSourceId"], {"KnowledgeBaseId": kb_id, "DataSourceId": source["dataSourceId"]})

    output = pathlib.Path(args.output).resolve()
    output.mkdir(parents=True, exist_ok=True)
    if additions:
        if args.check:
            raise RuntimeError("Import required: " + ", ".join(additions))
        for logical, resource in additions.items():
            serialized = json.dumps(resource)
            for target in desired["Resources"]:
                uses = f'"Ref": "{target}"' in serialized or f'"Fn::GetAtt": ["{target}"' in serialized or '${' + target in serialized
                if uses and target not in owned and target not in additions:
                    raise RuntimeError(f"{logical} depends on missing resource {target}")
        baseline.setdefault("Resources", {}).update(additions)
        baseline.setdefault("Parameters", {}).setdefault("DeployEnv", {"Type": "String", "Default": args.env})
        files = {"import-template.json": baseline, "resources-to-import.json": manifest}
        parameters = [{"ParameterKey": item["ParameterKey"], "UsePreviousValue": True} for item in (stack or {}).get("Parameters", [])]
        if not any(item["ParameterKey"] == "DeployEnv" for item in parameters):
            parameters.append({"ParameterKey": "DeployEnv", "ParameterValue": args.env})
        files["import-parameters.json"] = parameters
        for name, contents in files.items():
            (output / name).write_text(json.dumps(contents), encoding="utf-8")
        template_args = ["--template-body", "file://" + str(output / "import-template.json")]
        if (output / "import-template.json").stat().st_size > 51200:
            key = f"manual/chatbot-recovery/{output.name}/import-template.json"
            aws("s3", "cp", str(output / "import-template.json"), f"s3://{args.artifact_bucket}/{key}", "--only-show-errors")
            template_args = ["--template-url", f"https://{args.artifact_bucket}.s3.{args.region}.amazonaws.com/{key}"]
        change = aws("cloudformation", "create-change-set", "--stack-name", args.stack, "--change-set-name", "recover-chatbot-" + uuid.uuid4().hex[:12],
                     "--change-set-type", "IMPORT", *template_args, "--resources-to-import", "file://" + str(output / "resources-to-import.json"),
                     "--parameters", "file://" + str(output / "import-parameters.json"), "--capabilities", "CAPABILITY_NAMED_IAM")
        deadline = time.monotonic() + 300
        while True:
            plan = aws("cloudformation", "describe-change-set", "--change-set-name", change["Id"])
            if plan["Status"] == "CREATE_COMPLETE":
                break
            if plan["Status"] == "FAILED" or time.monotonic() > deadline:
                raise RuntimeError(plan.get("StatusReason", plan["Status"]))
            time.sleep(5)
        changes = [item["ResourceChange"] for item in plan["Changes"]]
        if len(changes) != len(additions) or any(item["Action"] != "Import" for item in changes) or {item["LogicalResourceId"] for item in changes} != set(additions):
            raise RuntimeError("Unexpected changes in resource import")
        print("Importing retained resources: " + ", ".join(additions), flush=True)
        aws("cloudformation", "execute-change-set", "--change-set-name", change["Id"])
        wait_stack(aws, args.stack)
    (output / "deployment-template.json").write_text(json.dumps(desired, ensure_ascii=False), encoding="utf-8")
    print("Deployment preparation complete", flush=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    for name in ("stack", "env", "region", "artifact-bucket", "template", "output"):
        parser.add_argument("--" + name, required=True)
    parser.add_argument("--profile", default="")
    parser.add_argument("--check", action="store_true")
    try:
        prepare(parser.parse_args())
    except Exception as error:
        print(f"Deployment preparation failed: {error}", file=sys.stderr)
        sys.exit(1)

"""Exercise retained KB recovery without AWS calls."""
import argparse
import importlib.util
import json
import pathlib
import tempfile
import unittest
from unittest.mock import patch


ROOT = pathlib.Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("prepare_deployment", pathlib.Path(__file__).with_name("prepare-deployment.py"))
deployment = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(deployment)


class RetainedKnowledgeBaseTest(unittest.TestCase):
    def test_import_without_knowledge_role_then_restore_template_reference(self):
        account = "123456789012"
        region = "ap-northeast-2"
        vector = f"arn:aws:s3vectors:{region}:{account}:bucket/chatbot-{region}-dev"
        role = f"arn:aws:iam::{account}:role/memeowhub-chatbot-knowledge-role-dev"
        imported = []

        def aws(*command, **kwargs):
            service, action = command[:2]
            if action == "describe-stacks":
                return None
            if action == "get-caller-identity":
                return {"Account": account, "Arn": f"arn:aws:iam::{account}:user/test"}
            if action in {"get-role", "describe-stack-resources"}:
                return None
            if action in {"get-bucket-location", "get-vector-bucket", "get-index"}:
                self.assertNotIn(account, command[-1].split(":bucket/")[-1])
                return {}
            if action == "list-knowledge-bases":
                return {"knowledgeBaseSummaries": [
                    {"name": f"chatbot-{kind}-dev", "knowledgeBaseId": kind}
                    for kind in ("commerce-catalog", "guide")
                ]}
            if action == "get-knowledge-base":
                kind = command[-1]
                return {"knowledgeBase": {
                    "name": f"chatbot-{kind}-dev", "status": "ACTIVE", "roleArn": role,
                    "knowledgeBaseConfiguration": {
                        "type": "VECTOR",
                        "vectorKnowledgeBaseConfiguration": {
                            "embeddingModelArn": f"arn:aws:bedrock:{region}::foundation-model/amazon.titan-embed-text-v2:0",
                            "embeddingModelConfiguration": {
                                "bedrockEmbeddingModelConfiguration": {"dimensions": 1024, "embeddingDataType": "FLOAT32"}
                            },
                        },
                    },
                    "storageConfiguration": {"type": "S3_VECTORS", "s3VectorsConfiguration": {"indexArn": vector + f"/index/{kind}-v1"}},
                }}
            if action == "list-data-sources":
                return {"dataSourceSummaries": []}
            if action == "create-change-set":
                manifest = command[command.index("--resources-to-import") + 1]
                imported.extend(json.loads(pathlib.Path(manifest.removeprefix("file://")).read_text(encoding="utf-8")))
                return {"Id": "test-change-set"}
            if action == "describe-change-set":
                return {"Status": "CREATE_COMPLETE", "Changes": [
                    {"ResourceChange": {"Action": "Import", "LogicalResourceId": item["LogicalResourceId"]}}
                    for item in imported
                ]}
            if action == "execute-change-set":
                return {}
            raise AssertionError(f"Unexpected AWS call: {command}")

        with tempfile.TemporaryDirectory() as output:
            args = argparse.Namespace(
                stack="test", env="dev", region=region, profile="", check=False,
                artifact_bucket="test", template=str(ROOT / "infra/cfn/chatbot/chatbot.yml"), output=output,
            )
            with patch.object(deployment, "Aws", return_value=aws):
                deployment.prepare(args)
            baseline = json.loads((pathlib.Path(output) / "import-template.json").read_text(encoding="utf-8"))
            desired = json.loads((pathlib.Path(output) / "deployment-template.json").read_text(encoding="utf-8"))
            self.assertNotIn("KnowledgeRole", baseline["Resources"])
            self.assertNotIn("CommerceCatalogKnowledgeBase", baseline["Resources"])
            self.assertIn("CommerceCatalogKnowledgeBaseId", desired["Parameters"])
            self.assertEqual(desired["Resources"]["DocumentBucket"]["Properties"]["BucketName"],
                             {"Fn::Sub": "memeowhub-chatbot-${AWS::Region}-${DeployEnv}"})
            self.assertEqual(desired["Resources"]["VectorBucket"]["Properties"]["VectorBucketName"],
                             {"Fn::Sub": "chatbot-${AWS::Region}-${DeployEnv}"})
            for prefix in ("Guide",):
                properties = baseline["Resources"][prefix + "KnowledgeBase"]["Properties"]
                self.assertEqual(properties["RoleArn"], role)
                self.assertEqual(properties["StorageConfiguration"]["S3VectorsConfiguration"]["IndexArn"],
                                 vector + f"/index/{prefix.lower()}-v1")
                self.assertEqual(properties["KnowledgeBaseConfiguration"]["VectorKnowledgeBaseConfiguration"]
                                 ["EmbeddingModelConfiguration"]["BedrockEmbeddingModelConfiguration"]["Dimensions"], 1024)
                self.assertNotIn("Fn::GetAtt", json.dumps(properties))
                self.assertEqual(desired["Resources"][prefix + "KnowledgeBase"]["Properties"]["RoleArn"],
                                 {"Fn::GetAtt": ["KnowledgeRole", "Arn"]})


if __name__ == "__main__":
    unittest.main()

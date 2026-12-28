"""Run at repository root after Gradle. Requires Python 3, jsonschema and Android SDK."""

import gzip
import hashlib
import json
import os
from pathlib import Path
import subprocess
import xml.etree.ElementTree as ET
import zipfile

import jsonschema

root = Path("app")
schema = json.loads(Path("docs/backup.schema.json").read_text())
jsonschema.Draft202012Validator.check_schema(schema)
validator = jsonschema.Draft202012Validator(
    schema, format_checker=jsonschema.FormatChecker()
)
fixture = json.loads((root / "src/test/resources/legacy.json").read_text())
validator.validate(fixture)
validator.validate(
    dict(
        format="beta-secretary",
        schemaVersion=1,
        appVersion="0.3-dev",
        exportedAt="2026-01-01T00:00:00Z",
        timeZone="Asia/Bangkok",
        data=fixture,
        included=list(fixture),
        excluded=[],
    )
)

tests = 0
for report in (root / "build/test-results/testDebugUnitTest").glob("TEST-*.xml"):
    suite = ET.parse(report).getroot()
    assert all(
        int(suite.attrib[k]) == 0 for k in ("errors", "failures", "skipped")
    ), report
    tests += int(suite.attrib["tests"])
assert tests >= 32, tests
assert not ET.parse(root / "build/reports/lint-results-debug.xml").findall("issue")
print("Unit tests", tests, "Lint clean. Both example formats validated.")

sdk = Path(os.environ["ANDROID_HOME"]) / "build-tools/34.0.0"
apk = root / "build/outputs/apk/debug/app-debug.apk"
subprocess.run([sdk / "apksigner", "verify", apk], check=True)
info = subprocess.check_output([sdk / "aapt", "dump", "badging", apk]).decode("utf-8")
assert "name='app.beta.secretary.dev' versionCode='3' versionName='0.3-dev'" in info
assert "android.permission.INTERNET" in info
assert "android.permission.FOREGROUND_SERVICE_SPECIAL_USE" in info
assert "sdkVersion:'26'" in info and "targetSdkVersion:'35'" in info
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    assert not any(
        n.endswith(
            (
                ".keystore",
                ".jks",
                "legacy.json",
                ".crt",
                ".pem",
                ".key",
                ".sqlite",
                ".tmp",
                ".env",
            )
        )
        for n in z.namelist()
    )
    art = json.loads(z.read("assets/beta_manifest.json"))
    assert len(art) == 75
    model_data = json.loads(z.read("assets/thai_intent.json"))
    for key, count in (("chat", 12), ("food", 6)):
        engine = model_data[key]
        assert len(engine["weights"]) == len(engine["answers"]) == count
        assert all(len(row) == len(engine["terms"]) for row in engine["weights"])
    for name in z.namelist():
        if name.endswith(".dex"):
            dex = z.read(name)
            assert all(
                marker not in dex
                for marker in (
                    b"-----BEGIN PRIVATE KEY",
                    b"BETA_MODEL_KEY",
                    b"127.0.0.1:19443",
                    b"local-ca.crt",
                )
            )
    names = {Path(n).name for n in z.namelist()}
    assert all(row[key] in names for row in art for key in ("asset", "chibiAsset"))
    with gzip.open(root / "src/main/assets/tha.traineddata.gz") as model:
        assert model.read() == z.read("assets/tha.traineddata")
print("Development APK verified", hashlib.sha256(apk.read_bytes()).hexdigest())

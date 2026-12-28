"""Use a local TLS stand-in for the optional provider. No real account or model required."""

from http.server import BaseHTTPRequestHandler, HTTPServer
import json
import os
import secrets
import ssl
from threading import Thread
from unittest import IsolatedAsyncioTestCase, main
from unittest.mock import patch

from fastapi import HTTPException
from gateway import generate


class FakeProvider(BaseHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def do_POST(self):
        if self.headers["Authorization"] != "Bearer " + self.server.key:
            self.send_error(401)
            return
        self.server.payload = json.loads(
            self.rfile.read(int(self.headers["Content-Length"]))
        )
        if self.path == "/redirect":
            self.send_response(307)
            self.send_header("Location", "/generate")
            self.end_headers()
            return
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(
            json.dumps(dict(choices=[dict(message=dict(content="ตัวอย่าง"))])).encode()
        )


class ProviderTest(IsolatedAsyncioTestCase):
    def setUp(self):
        self.server = HTTPServer(("127.0.0.1", 0), FakeProvider)
        self.addCleanup(self.server.server_close)
        tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        tls.load_cert_chain(os.environ["BETA_CERT"], os.environ["BETA_KEY"])
        self.server.socket = tls.wrap_socket(self.server.socket, server_side=True)
        self.server.key = secrets.token_urlsafe()
        worker = Thread(target=self.server.serve_forever, args=(0.05,), daemon=True)
        worker.start()
        self.addCleanup(self.server.shutdown)
        self.url = "https://127.0.0.1:" + str(self.server.server_port)
        env = patch.dict(
            os.environ,
            BETA_MODEL_URL=self.url + "/generate",
            BETA_MODEL_KEY=self.server.key,
            BETA_MODEL_NAME="synthetic",
            SSL_CERT_FILE=os.environ["BETA_CERT"],
            NO_PROXY="127.0.0.1",
            no_proxy="127.0.0.1",
        )
        env.start()
        self.addCleanup(env.stop)

    async def test_adapter(self):
        for feature in ("CHAT", "REVIEW", "FOOD"):
            text = "ข้อความทดสอบ"
            image = "/9j/AA==" if feature == "FOOD" else None
            self.assertEqual(await generate(feature, text, image), "ตัวอย่าง")
            body = self.server.payload
            self.assertEqual(body["model"], "synthetic")
            self.assertNotIn(self.server.key, str(body))
            parts = body["messages"][1]["content"]
            self.assertEqual(parts[0], dict(type="text", text=text))
            self.assertEqual(len(parts), 2 if image else 1)
            if image:
                self.assertEqual(
                    parts[1]["image_url"]["url"], "data:image/jpeg;base64," + image
                )

    async def test_redirect_blocked(self):
        os.environ["BETA_MODEL_URL"] = self.url + "/redirect"
        with self.assertRaises(HTTPException) as failure:
            await generate("CHAT", "hello", None)
        self.assertEqual(failure.exception.status_code, 502)


if __name__ == "__main__":
    main(verbosity=2)

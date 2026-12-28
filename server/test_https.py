"""Run against a private, isolated instance with the same BETA_DB and BETA_CERT."""

import json
import os
import ssl
import unittest
import httpx
from gateway import issue, notify, database
from contextlib import closing


class GatewayTest(unittest.TestCase):
    def setUp(self):
        ctx = ssl.create_default_context(cafile=os.environ["BETA_CERT"])
        self.client = httpx.Client(
            base_url="https://127.0.0.1:19443", verify=ctx, trust_env=False, timeout=12
        )
        self.addCleanup(self.client.close)
        self.code = issue()
        response = self.client.post("/pair", json=dict(code=self.code))
        self.assertEqual(response.status_code, 200)
        self.device = response.json()["device"]
        self.client.headers["Authorization"] = "Bearer " + response.json()["token"]
        self.addCleanup(self.client.post, "/unlink")

    def test_reuse_and_revocation(self):
        self.assertEqual(
            self.client.post("/pair", json=dict(code=self.code)).status_code, 401
        )
        self.assertEqual(self.client.post("/unlink").status_code, 200)
        self.assertEqual(self.client.post("/test").status_code, 401)
        self.assertEqual(self.client.get("/events").status_code, 401)

    def test_ai(self):
        for feature, prompt, part in [
            ("CHAT", "ช่วยวางแผนงาน", "เผื่อเวลาเดินทาง"),
            ("CHAT", "อยากออกกำลังกาย", "ระดับเบา"),
            ("CHAT", "ช่วยจัดตารางงานให้หน่อยค่ะ", "เผื่อเวลาเดินทาง"),
            ("CHAT", "ประชุมชนกันทำยังไง", "ตรวจช่วงที่ชน"),
            ("CHAT", "อยากนอนเร็วขึ้น", "เวลาตื่น"),
            ("CHAT", "ลืมดื่มน้ำบ่อยมาก", "ขนาดขวด"),
            ("CHAT", "แนะนำวิธีออกกำลังกายหน่อย", "ระดับเบา"),
            ("CHAT", "นั่งหน้าคอมนาน", "ผ่อนหัวไหล่"),
            ("CHAT", "รู้สึกหมดกำลังใจ", "ลองพัก"),
            ("CHAT", "เลือกชุดไปทำงาน", "เสื้อที่ใส่สบาย"),
            ("CHAT", "อยากจดรายรับวันนี้", "เปิดการเงิน"),
            ("CHAT", "สำรองข้อมูลยังไงดี", "เก็บต้นฉบับ"),
            ("CHAT", "กินอะไรดีคืนนี้", "จัดมื้อ"),
            ("CHAT", "สวัสดีครับ", "สวัสดีค่ะ"),
            ("CHAT", "xyz?", "ยังไม่เจอคำตอบ"),
            ("FOOD", "ไข่ต้ม 2 ฟอง", "78 kcal"),
            ("FOOD", "ข้าวสวย 2 ทัพพี", "80 kcal"),
            ("FOOD", "กล้วยหอม 2 ผล", "105 kcal"),
            ("FOOD", "นมจืด 1 กล่อง", "125 kcal"),
            ("FOOD", "ข้าวกล้อง 200 กรัม", "120 kcal"),
            ("FOOD", "ชาไข่มุก", "ยังระบุอาหารไม่ได้"),
            ("FOOD", "ไข่ต้มและข้าวสวย", "ยังระบุอาหารไม่ได้"),
            ("FOOD", "อกไก่ย่าง 200 กรัม", "165 kcal"),
            ("SEARCH", "ย้ายเครื่อง", "สำรอง"),
            ("REVIEW", "ยังไม่ได้บันทึก", "1 หมวด"),
        ]:
            result = self.client.post("/ask", json=dict(feature=feature, text=prompt))
            self.assertEqual(result.status_code, 200)
            self.assertIn(part, result.json()["answer"])
            self.assertEqual(result.headers["Cache-Control"], "no-store")

    def test_validation(self):
        for payload, status in [
            (dict(feature="CHAT", text="hello", name="private"), 400),
            (dict(feature="CHAT", text="hello", jpeg="wrong"), 400),
            (dict(feature="FOOD", text="", jpeg="/9j/AA=="), 422),
            (dict(feature="FOOD", text="test", jpeg="/9j/AA=="), 400),
            (dict(feature="CHAT", text="hello", external="true"), 400),
            (dict(feature="CHAT", text="x" * 540000), 413),
            (dict(feature="CHAT", text=""), 400),
        ]:
            self.assertEqual(self.client.post("/ask", json=payload).status_code, status)
        if not os.getenv("BETA_MODEL_URL"):
            self.assertEqual(
                self.client.post(
                    "/ask", json=dict(feature="CHAT", text="hello", external=True)
                ).status_code,
                503,
            )

    def test_reject_malformed_input(self):
        for payload in [b"[]", b"{", rb'{"feature":"CHAT","text":"\ud800"}']:
            self.assertEqual(self.client.post("/ask", content=payload).status_code, 400)

    def test_stream_and_resume(self):
        other = self.client.post("/pair", json=dict(code=issue())).json()
        with self.client.stream("GET", "/events") as r:
            self.assertEqual(r.status_code, 200)
            notify(other["device"], "message")
            first = notify(self.device, "reminder")
            payload = next(
                json.loads(line[6:])
                for line in r.iter_lines()
                if line.startswith("data: ")
            )
            self.assertEqual(payload, dict(kind="reminder", id=first))
        second = self.client.post("/test").json()["id"]
        with self.client.stream("GET", "/events", params=dict(after=first)) as r:
            payload = next(
                json.loads(line[6:])
                for line in r.iter_lines()
                if line.startswith("data: ")
            )
            self.assertEqual(payload, dict(kind="test", id=second))
        self.client.post(
            "/unlink", headers={"Authorization": "Bearer " + other["token"]}
        )

    def test_no_content_in_storage(self):
        marker = "private synthetic message"
        self.client.post(
            "/ask", json=dict(feature="CHAT", text=marker)
        ).raise_for_status()
        with closing(database()) as db:
            saved = " ".join(db.iterdump())
            self.assertNotIn(marker, saved)
            self.assertNotIn(self.code, saved)
            self.assertNotIn(self.client.headers["Authorization"][7:], saved)


if __name__ == "__main__":
    unittest.main(verbosity=2)

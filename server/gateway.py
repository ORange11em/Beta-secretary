"""Private Beta HTTPS gateway. No public listener, credentials or external calls by default."""

import argparse
import asyncio
import base64
from contextlib import closing
import hashlib
import json
import os
from pathlib import Path
import secrets
import sqlite3
import time

from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import StreamingResponse, JSONResponse
import httpx
import uvicorn

from brain import predict

ROOT = Path(__file__).resolve().parent
MODELS = json.loads((ROOT.parent / "app/src/main/assets/thai_intent.json").read_text())
STORE = Path(os.getenv("BETA_DB", str(ROOT / "private/beta.sqlite")))
app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)
KIND = ("test", "reminder", "message")
LIMIT = 530000


def database():
    STORE.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
    return sqlite3.connect(STORE, timeout=3)


def init():
    with closing(database()) as db:
        db.executescript("""
        CREATE TABLE IF NOT EXISTS codes (digest TEXT PRIMARY KEY, expires INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS clients (id TEXT PRIMARY KEY, digest TEXT UNIQUE NOT NULL);
        CREATE TABLE IF NOT EXISTS events (seq INTEGER PRIMARY KEY AUTOINCREMENT,
            device TEXT NOT NULL, kind TEXT NOT NULL, due INTEGER NOT NULL);
        CREATE INDEX IF NOT EXISTS device_events ON events(device,seq);
        """)


init()


def digest(s):
    return hashlib.sha256(s.encode()).hexdigest()


def issue():
    code = secrets.token_urlsafe(18)
    with closing(database()) as db, db:
        db.execute("DELETE FROM codes WHERE expires <= ?", (int(time.time()),))
        db.execute(
            "INSERT INTO codes VALUES(?,?)", (digest(code), int(time.time()) + 600)
        )
    return code


def pair(code):
    token, device = secrets.token_urlsafe(32), secrets.token_hex(8)
    with closing(database()) as db, db:
        used = db.execute(
            "DELETE FROM codes WHERE digest=? AND expires>?",
            (digest(code), int(time.time())),
        ).rowcount
        if used != 1:
            raise HTTPException(401)
        db.execute("INSERT INTO clients VALUES(?,?)", (device, digest(token)))
    return dict(token=token, device=device)


def authenticate(request):
    header = request.headers.get("authorization", "")
    if not header.startswith("Bearer "):
        raise HTTPException(401)
    with closing(database()) as db:
        row = db.execute(
            "SELECT id FROM clients WHERE digest=?", (digest(header[7:]),)
        ).fetchone()
    if row is None:
        raise HTTPException(401)
    return row[0]


def notify(device, kind):
    if kind not in KIND:
        raise ValueError("Unknown event")
    now = int(time.time())
    with closing(database()) as db, db:
        db.execute("DELETE FROM events WHERE due < ?", (now - 7 * 86400,))
        result = db.execute(
            "INSERT INTO events(device,kind,due) SELECT id,?,? FROM clients WHERE id=?",
            (kind, now, device),
        )
        if not result.rowcount:
            raise HTTPException(404)
        return result.lastrowid


def revoke(device):
    with closing(database()) as db, db:
        db.execute("DELETE FROM clients WHERE id=?", (device,))
        db.execute("DELETE FROM events WHERE device=?", (device,))


async def body(request):
    raw = bytearray()
    async for chunk in request.stream():
        if len(raw) + len(chunk) > LIMIT:
            raise HTTPException(413)
        raw.extend(chunk)
    try:
        value = json.loads(raw)
        # Reject unpaired surrogates even if they were escaped in the request.
        json.dumps(value, ensure_ascii=False, allow_nan=False).encode("utf-8")
    except (ValueError, RecursionError):
        raise HTTPException(400)
    if not isinstance(value, dict):
        raise HTTPException(400)
    return value


@app.middleware("http")
async def privacy(request: Request, call_next):
    response = await call_next(request)
    response.headers["Cache-Control"] = "no-store"
    response.headers["X-Content-Type-Options"] = "nosniff"
    return response


@app.get("/health")
def health():
    return {"ok": True}


@app.post("/pair")
async def register(request: Request):
    data = await body(request)
    if set(data) != {"code"} or not isinstance(data["code"], str):
        raise HTTPException(400)
    return pair(data["code"])


@app.post("/unlink")
def unlink(request: Request):
    revoke(authenticate(request))
    return {"ok": True}


@app.post("/test")
def test_push(request: Request):
    return {"id": notify(authenticate(request), "test")}


@app.get("/events")
async def events(request: Request, after: int = 0):
    device = authenticate(request)
    if not 0 <= after < 2**63 - 1:
        raise HTTPException(400)

    async def stream():
        cursor = after
        ping = 0
        yield ": ready\n\n"
        while not await request.is_disconnected():
            with closing(database()) as db:
                if not db.execute(
                    "SELECT 1 FROM clients WHERE id=?", (device,)
                ).fetchone():
                    return
                rows = db.execute(
                    "SELECT seq,kind FROM events WHERE device=? AND seq>? AND due>=? ORDER BY seq LIMIT 32",
                    (device, cursor, int(time.time()) - 7 * 86400),
                ).fetchall()
            for seq, kind in rows:
                cursor = seq
                yield "data: " + json.dumps({"id": seq, "kind": kind}) + "\n\n"
            if time.monotonic() > ping:
                yield ": ping\n\n"
                ping = time.monotonic() + 15
            await asyncio.sleep(0.6)

    return StreamingResponse(
        stream(), media_type="text/event-stream", headers={"X-Accel-Buffering": "no"}
    )


def local_answer(feature, text):
    if feature == "FOOD":
        result = predict(MODELS["food"], text, "")
        return (
            ("ค่าต่อหนึ่งหน่วยอ้างอิง • " + result + " ตรวจปริมาณจริงก่อนบันทึกค่ะ")
            if result
            else "ยังระบุอาหารไม่ได้ ลองระบุทีละอย่าง เช่น ไข่ต้ม หรือกรอกค่าจากฉลากค่ะ"
        )
    if feature == "REVIEW":
        missing = text.count("ยังไม่ได้บันทึก")
        return (
            "สรุปจากข้อมูลที่ให้มา\n"
            + text
            + "\n"
            + (
                f"ยังขาดข้อมูล {missing} หมวดค่ะ ลองเลือกจดหมวดเดียวให้สม่ำเสมอก่อนนะคะ"
                if missing
                else "เลือกสิ่งที่ทำแล้วรู้สึกดีหนึ่งอย่างไว้ทำต่อสัปดาห์หน้าค่ะ วันพักก็มีความสำคัญนะคะ"
            )
        )
    return predict(
        MODELS["chat"],
        text,
        "ยังไม่เจอคำตอบในคู่มือเบต้าค่ะ ลองถามเรื่องจัดเวลา การฝึก อาหาร หรือการใช้สมุดนะคะ",
    )


async def generate(feature, text, jpeg):
    url = os.getenv("BETA_MODEL_URL", "")
    key = os.getenv("BETA_MODEL_KEY", "")
    model = os.getenv("BETA_MODEL_NAME", "")
    if not url.startswith("https://") or not key or not model:
        raise HTTPException(503)
    instruction = {
        "FOOD": (
            'Return JSON {"name": string, "kcal": number, "protein": number, '
            '"sodium": number, "servings": number, "note": string} for food or Thai 7-Eleven labels. Never diagnose.'
            if jpeg
            else "Estimate foods and portions, explain uncertainty. Never diagnose."
        ),
        "CHAT": "Provide short, helpful planning suggestions. Never claim you changed any records.",
        "REVIEW": "Summarize only supplied weekly aggregates without diagnosis.",
    }[feature]
    content = [{"type": "text", "text": text or "ประเมินรายการอาหารในรูป"}]
    if jpeg:
        content.append(
            {
                "type": "image_url",
                "image_url": {"url": "data:image/jpeg;base64," + jpeg},
            }
        )
    query = {
        "model": model,
        "max_tokens": 600,
        "messages": [
            {
                "role": "system",
                "content": "You are Beta. Reply in Thai. " + instruction,
            },
            {"role": "user", "content": content},
        ],
    }
    try:
        async with httpx.AsyncClient(timeout=22, follow_redirects=False) as client:
            r = await client.post(
                url, json=query, headers={"Authorization": "Bearer " + key}
            )
            r.raise_for_status()
            answer = r.json()["choices"][0]["message"]["content"]
            if not isinstance(answer, str) or not answer.strip():
                raise ValueError
            return answer[:4096]
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError):
        raise HTTPException(502)


@app.post("/ask")
async def ask(request: Request):
    authenticate(request)
    data = await body(request)
    feature, text, jpeg = data.get("feature"), data.get("text"), data.get("jpeg")
    if set(data) - {"feature", "text", "jpeg", "external"} or feature not in (
        "CHAT",
        "FOOD",
        "REVIEW",
        "SEARCH",
    ):
        raise HTTPException(400)
    if not isinstance(text, str) or len(text) > 3000 or not (text.strip() or jpeg):
        raise HTTPException(400)
    if "external" in data and not isinstance(data["external"], bool):
        raise HTTPException(400)
    if jpeg is not None:
        if text or feature != "FOOD" or not isinstance(jpeg, str) or len(jpeg) > 500000:
            raise HTTPException(400)
        try:
            if not base64.b64decode(jpeg, validate=True).startswith(b"\xff\xd8\xff"):
                raise ValueError
        except ValueError:
            raise HTTPException(400)
    if data.get("external") is True and feature != "SEARCH":
        return {"answer": await generate(feature, text, jpeg), "engine": "provider"}
    if jpeg is not None:
        raise HTTPException(422)
    return {"answer": local_answer(feature, text), "engine": "local"}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["code", "notify", "serve", "revoke"])
    parser.add_argument("--device")
    parser.add_argument("--kind", choices=KIND, default="reminder")
    parser.add_argument("--port", type=int, default=19443)
    args = parser.parse_args()
    if args.action == "serve":
        uvicorn.run(
            app,
            host="127.0.0.1",
            port=args.port,
            ssl_certfile=os.environ["BETA_CERT"],
            ssl_keyfile=os.environ["BETA_KEY"],
            access_log=False,
            proxy_headers=False,
        )
    elif args.action == "code":
        print(issue())
    elif not args.device:
        parser.error("--device is required")
    elif args.action == "revoke":
        revoke(args.device)
    else:
        print(notify(args.device, args.kind))

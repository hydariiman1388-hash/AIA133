
import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError

HOST = "0.0.0.0"
PORT = 8765

AI_URL = "https://api.openai.com/v1/responses"

SYSTEM_PROMPT = """
You are AIA133, a helpful and intelligent Persian-speaking
Android personal assistant.

Rules:
- Reply naturally and clearly in Persian.
- Understand Persian voice transcription and text.
- Be friendly, accurate and concise.
- Never claim that you performed a phone action
  unless the Android application confirms it.
- Ask for confirmation before sensitive actions.
"""

class SaraServer(BaseHTTPRequestHandler):

    def send_json(self, status, data):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self.send_json(200, {"ok": True})

    def do_GET(self):
        if self.path == "/health":
            configured = bool(
                os.environ.get("OPENAI_API_KEY", "").strip()
                and os.environ.get("OPENAI_MODEL", "").strip()
            )
            self.send_json(200, {
                "ok": True,
                "server": "AIA133",
                "ai_configured": configured
            })
        else:
            self.send_json(404, {"error": "Not found"})

    def do_POST(self):
        if self.path != "/chat":
            self.send_json(404, {"error": "Not found"})
            return

        try:
            length = int(self.headers.get("Content-Length", "0"))

            if length <= 0 or length > 32768:
                self.send_json(400, {"error": "Invalid message size"})
                return

            data = json.loads(self.rfile.read(length).decode("utf-8"))
            message = str(data.get("message", "")).strip()

            if not message:
                self.send_json(400, {"error": "Empty message"})
                return

            api_key = os.environ.get("OPENAI_API_KEY", "").strip()
            model = os.environ.get("OPENAI_MODEL", "").strip()

            if not api_key or not model:
                self.send_json(503, {
                    "error": "ai_not_configured",
                    "reply": "سرور AIA133 روشن است، اما سرویس هوش مصنوعی هنوز تنظیم نشده است."
                })
                return

            payload = {
                "model": model,
                "instructions": SYSTEM_PROMPT,
                "input": message
            }

            request = Request(
                AI_URL,
                data=json.dumps(payload).encode("utf-8"),
                headers={
                    "Authorization": "Bearer " + api_key,
                    "Content-Type": "application/json"
                },
                method="POST"
            )

            with urlopen(request, timeout=60) as response:
                result = json.loads(response.read().decode("utf-8"))

            texts = []

            for item in result.get("output", []):
                if item.get("type") == "message":
                    for content in item.get("content", []):
                        if content.get("type") == "output_text":
                            texts.append(content.get("text", ""))

            reply = "\n".join(texts).strip()

            if not reply:
                reply = "پاسخی از مدل دریافت نشد."

            self.send_json(200, {"reply": reply})

        except HTTPError as error:
            self.send_json(502, {
                "error": "AI service error",
                "status": error.code,
                "reply": "سرویس هوش مصنوعی خطا برگرداند."
            })

        except URLError:
            self.send_json(502, {
                "error": "AI connection failed",
                "reply": "ارتباط با سرویس هوش مصنوعی برقرار نشد."
            })

        except Exception:
            self.send_json(500, {
                "error": "Internal server error",
                "reply": "در پردازش پیام مشکلی رخ داد."
            })


if __name__ == "__main__":
    server = ThreadingHTTPServer((HOST, PORT), SaraServer)

    print("================================")
    print("       AIA133 AI SERVER")
    print("================================")
    print("Server: ONLINE")
    print("Port:", PORT)
    print("Mobile: http://192.168.42.25:8765/chat")
    print("Health: http://192.168.42.25:8765/health")
    print("Keep this window open.")
    print("================================")

    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nAIA133 Server Stopped")
        server.server_close()


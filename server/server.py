
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
import urllib.request
import urllib.error

# آدرس‌دهی برای دسترسی موبایل در شبکه محلی
HOST = "0.0.0.0"
PORT = 8765


class Handler(BaseHTTPRequestHandler):

    def send_json(self, status, data):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")

        self.send_response(status)
        self.send_header(
            "Content-Type",
            "application/json; charset=utf-8"
        )
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.send_header("Access-Control-Allow-Methods", "POST, OPTIONS")
        self.end_headers()

        self.wfile.write(body)

    def do_OPTIONS(self):
        self.send_json(200, {"ok": True})

    def do_POST(self):

        if self.path != "/chat":
            self.send_json(404, {"error": "مسیر پیدا نشد"})
            return

        try:
            length = int(self.headers.get("Content-Length", "0"))

            if length <= 0 or length > 100000:
                self.send_json(400, {"error": "اندازه پیام نامعتبر است"})
                return

            payload = json.loads(
                self.rfile.read(length).decode("utf-8")
            )

            message = str(payload.get("message", "")).strip()

            if not message:
                self.send_json(400, {"error": "پیام خالی است"})
                return

            api_key = os.environ.get("OPENAI_API_KEY")
            model = os.environ.get("OPENAI_MODEL")

            # اگر کلید هوش مصنوعی تنظیم نشده باشد
            if not api_key or not model:
                self.send_json(200, {
                    "reply": (
                        "پیامت به سرور AIA133 رسید! "
                        "برای پاسخ هوشمند باید سرویس هوش مصنوعی "
                        "را به سرور متصل کنیم."
                    )
                })
                return

            request_data = json.dumps({
                "model": model,
                "messages": [
                    {"role": "user", "content": message}
                ]
            }).encode("utf-8")

            req = urllib.request.Request(
                "https://api.openai.com/v1/chat/completions",
                data=request_data,
                headers={
                    "Authorization": f"Bearer {api_key}",
                    "Content-Type": "application/json"
                },
                method="POST"
            )

            with urllib.request.urlopen(req, timeout=60) as response:
                result = json.loads(
                    response.read().decode("utf-8")
                )

            answer = result["choices"][0]["message"]["content"]

            self.send_json(200, {"reply": answer})

        except urllib.error.HTTPError as error:
            self.send_json(502, {
                "error": f"خطای سرویس هوش مصنوعی: HTTP {error.code}"
            })

        except Exception:
            self.send_json(500, {
                "error": "خطای داخلی سرور"
            })


if __name__ == "__main__":
    print("AIA133 Server Started")
    print("Mobile connection: http://192.168.42.25:8765/chat")
    print("Keep this window open.")

    server = ThreadingHTTPServer((HOST, PORT), Handler)
    server.serve_forever()

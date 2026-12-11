from http.server import BaseHTTPRequestHandler, HTTPServer
import json
import os
import urllib.request
import urllib.error

HOST = "127.0.0.1"
PORT = 8765

class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, data):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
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
            return self.send_json(404, {"error": "مسیر پیدا نشد"})
        try:
            length = int(self.headers.get("Content-Length", "0"))
            payload = json.loads(self.rfile.read(length).decode("utf-8"))
            message = str(payload.get("message", "")).strip()
            if not message:
                return self.send_json(400, {"error": "پیام خالی است"})

            api_key = os.environ.get("OPENAI_API_KEY")
            model = os.environ.get("OPENAI_MODEL")
            if not api_key or not model:
                return self.send_json(200, {
                    "reply": "سرور دریافت پیام را انجام داد. برای پاسخ هوشمند، OPENAI_API_KEY و OPENAI_MODEL را در محیط سرور تنظیم کنید."
                })

            request_data = json.dumps({
                "model": model,
                "messages": [{"role": "user", "content": message}]
            }).encode("utf-8")
            req = urllib.request.Request(
                "https://api.openai.com/v1/chat/completions",
                data=request_data,
                headers={"Authorization": f"Bearer {api_key}",
                         "Content-Type": "application/json"},
                method="POST"
            )
            with urllib.request.urlopen(req, timeout=60) as response:
                result = json.loads(response.read().decode("utf-8"))
            answer = result["choices"][0]["message"]["content"]
            return self.send_json(200, {"reply": answer})
        except urllib.error.HTTPError as e:
            return self.send_json(502, {"error": f"خطای سرویس هوش مصنوعی: HTTP {e.code}"})
        except Exception:
            return self.send_json(500, {"error": "خطای داخلی سرور"})

if __name__ == "__main__":
    print(f"AIA133 server listening on http://{HOST}:{PORT}")
    HTTPServer((HOST, PORT), Handler).serve_forever()

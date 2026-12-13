import os
import http.server
import socketserver
import mimetypes

PORT = 3000

HTML_CONTENT = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Earn & Pay - Download APK</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; }
    body {
      background: radial-gradient(circle at top, #20174D 0%, #0D0E1F 60%, #06070E 100%);
      color: #FFFFFF;
      min-height: 100vh;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 24px;
      text-align: center;
    }
    .card {
      background: rgba(26, 21, 60, 0.85);
      border: 1px solid rgba(139, 92, 246, 0.4);
      border-radius: 28px;
      padding: 36px 24px;
      max-width: 440px;
      width: 100%;
      box-shadow: 0 20px 40px rgba(0, 0, 0, 0.6), 0 0 50px rgba(139, 92, 246, 0.2);
      backdrop-filter: blur(12px);
    }
    .logo-container {
      width: 88px;
      height: 88px;
      border-radius: 22px;
      background: linear-gradient(135deg, #4F46E5, #9333EA);
      margin: 0 auto 20px;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 10px 25px rgba(99, 102, 241, 0.5);
      font-size: 40px;
    }
    h1 { font-size: 28px; font-weight: 800; letter-spacing: -0.5px; margin-bottom: 6px; }
    .tagline { color: #A5B4FC; font-size: 14px; font-weight: 500; margin-bottom: 24px; }
    .badge {
      display: inline-block;
      background: rgba(16, 185, 129, 0.2);
      border: 1px solid #10B981;
      color: #34D399;
      padding: 4px 12px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 700;
      margin-bottom: 20px;
    }
    .features {
      text-align: left;
      background: rgba(13, 16, 38, 0.7);
      border-radius: 16px;
      padding: 16px;
      margin-bottom: 28px;
      font-size: 13px;
      line-height: 1.8;
      color: #E2E8F0;
    }
    .features li { list-style: none; display: flex; align-items: center; gap: 8px; }
    .btn-download {
      display: block;
      width: 100%;
      padding: 16px;
      background: linear-gradient(135deg, #4F46E5 0%, #7C3AED 50%, #A855F7 100%);
      color: #FFFFFF;
      text-decoration: none;
      font-size: 16px;
      font-weight: 700;
      border-radius: 16px;
      box-shadow: 0 10px 25px rgba(99, 102, 241, 0.4);
      transition: transform 0.2s, box-shadow 0.2s;
    }
    .btn-download:hover {
      transform: translateY(-2px);
      box-shadow: 0 14px 30px rgba(99, 102, 241, 0.6);
    }
    .btn-download:active { transform: translateY(1px); }
    .size-info { font-size: 12px; color: #94A3B8; margin-top: 10px; }
    .footer { margin-top: 24px; font-size: 11px; color: #64748B; }
  </style>
</head>
<body>
  <div class="card">
    <div class="logo-container">💎</div>
    <h1>Earn &amp; Pay</h1>
    <div class="tagline">Complete Tasks, Earn Rewards &amp; Get Paid</div>
    <div class="badge">✓ Ready to Install (v1.0.0)</div>
    
    <div class="features">
      <li>💰 <b>$0.30 (30 pts)</b> per referral share</li>
      <li>⚡ <b>Instant UPI &amp; Bank</b> withdrawals</li>
      <li>🔥 <b>Firebase &amp; Room</b> cloud persistence</li>
      <li>🛡️ <b>Phone &amp; SMS</b> verification security</li>
      <li>🎮 Daily bonuses, surveys &amp; lucky wheel</li>
    </div>

    <a href="/earn-pay-debug.apk" download="earn-pay-debug.apk" class="btn-download">
      📥 Download APK (30 MB)
    </a>
    <div class="size-info">Direct download for any Android device (OS 7.0+)</div>
  </div>
  <div class="footer">Earn &amp; Pay &bull; Package: com.aistudio.earnpay.rqwvnm</div>
</body>
</html>
"""

class CustomHandler(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        if self.path in ('/', '/index.html'):
            self.send_response(200)
            self.send_header('Content-Type', 'text/html; charset=utf-8')
            self.send_header('Content-Length', str(len(HTML_CONTENT.encode('utf-8'))))
            self.end_headers()
            self.wfile.write(HTML_CONTENT.encode('utf-8'))
            return
        
        if self.path in ('/earn-pay-debug.apk', '/app-debug.apk'):
            apk_path = os.path.join(os.getcwd(), 'earn-pay-debug.apk')
            if not os.path.exists(apk_path):
                apk_path = os.path.join(os.getcwd(), 'app/build/outputs/apk/debug/app-debug.apk')
            if os.path.exists(apk_path):
                file_size = os.path.getsize(apk_path)
                self.send_response(200)
                self.send_header('Content-Type', 'application/vnd.android.package-archive')
                self.send_header('Content-Disposition', 'attachment; filename="earn-pay-debug.apk"')
                self.send_header('Content-Length', str(file_size))
                self.end_headers()
                with open(apk_path, 'rb') as f:
                    while chunk := f.read(65536):
                        self.wfile.write(chunk)
                return

        super().do_GET()

if __name__ == '__main__':
    socketserver.TCPServer.allow_reuse_address = True
    with socketserver.TCPServer(('0.0.0.0', PORT), CustomHandler) as httpd:
        print(f"Serving on port {PORT}")
        httpd.serve_forever()

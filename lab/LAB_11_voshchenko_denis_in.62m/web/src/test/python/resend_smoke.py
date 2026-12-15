"""Інтеграційна перевірка розсилки через HTTP API без реального Resend.

Скрипт піднімає локальний приймач, який повторює контракт POST https://api.resend.com/emails,
і керує запущеним застосунком (RESEND_API_URL має вказувати на цей приймач, а RESEND_API_KEY
може бути будь-яким тестовим рядком). Реальні листи не надсилаються.
"""
import argparse
import json
import os
import re
import pathlib
import threading
from http.cookiejar import CookieJar
from http.server import BaseHTTPRequestHandler, HTTPServer
from html.parser import HTMLParser
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import HTTPCookieProcessor, HTTPRedirectHandler, Request, build_opener, urlopen
from uuid import uuid4

API_KEY = os.environ.get("RESEND_API_KEY", "re_local_test_key")
received = []
mode = {"status": 200}


class FakeResend(BaseHTTPRequestHandler):
    def do_POST(self):
        payload = json.loads(self.read_body().decode("utf-8"))
        received.append({"path": self.path, "auth": self.headers.get("Authorization"),
                         "type": self.headers.get("Content-Type"), "body": payload})
        status = mode["status"]
        body = json.dumps({"id": str(uuid4())} if status == 200 else
                          {"message": "You can only send testing emails to your own email address"}).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def read_body(self):
        if "chunked" in self.headers.get("Transfer-Encoding", "").lower():
            data = b""
            while True:
                size = int(self.rfile.readline().strip().split(b";")[0], 16)
                if size == 0:
                    self.rfile.readline()
                    return data
                data += self.rfile.read(size)
                self.rfile.readline()
        return self.rfile.read(int(self.headers.get("Content-Length", 0)))

    def log_message(self, *args):
        pass


class CsrfForm(HTMLParser):
    token = None

    def handle_starttag(self, tag, attrs):
        fields = dict(attrs)
        if tag == "input" and fields.get("name") == "_csrf":
            self.token = fields.get("value")


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def form_token(session, url):
    parser = CsrfForm()
    with session.open(url, timeout=10) as response:
        parser.feed(response.read().decode("utf-8"))
    assert parser.token, "У формі немає CSRF-токена"
    return parser.token


def login(base, email, password):
    session = build_opener(HTTPCookieProcessor(CookieJar()))
    data = urlencode({"username": email, "password": password, "_csrf": form_token(session, base + "/login")}).encode()
    with session.open(Request(base + "/login", data=data), timeout=10) as response:
        return session, urlsplit(response.geturl()).path


def create_book(base, session, title, year):
    csrf = form_token(session, base + "/books/add")
    payload = json.dumps({"title": title, "author": "Тест", "pubYear": year}).encode()
    return session.open(Request(base + "/api/books", data=payload,
                                headers={"Content-Type": "application/json", "X-CSRF-TOKEN": csrf}), timeout=10)


def register(base, email, password, nickname="Читач"):
    anonymous = build_opener(HTTPCookieProcessor(CookieJar()), NoRedirect)
    data = urlencode({"email": email, "password": password, "nickname": nickname,
                      "_csrf": form_token(anonymous, base + "/register")}).encode()
    try:
        with anonymous.open(Request(base + "/register", data=data), timeout=10) as response:
            return response.status, response.headers.get("Location")
    except HTTPError as error:
        return error.code, error.headers.get("Location")


def dump(directory, name, html):
    if directory:
        path = pathlib.Path(directory)
        path.mkdir(parents=True, exist_ok=True)
        (path / name).write_text(html, encoding="utf-8")


def verify(base, admin_email, admin_password, owner_email, dump_dir=None):
    admin, landing = login(base, admin_email, admin_password)
    assert landing == "/books", "Вхід адміністратора не вдався"

    for year in (1999, 2000):
        received.clear()
        title = f"Контроль & {year} {uuid4().hex[:8]}"
        with create_book(base, admin, title, year) as response:
            assert response.status == 201 and response.headers["X-Notification-Status"] == "sent"
            book = json.load(response)
        assert len(received) == 1, "Очікувався один виклик Resend"
        request = received[0]
        body = request["body"]
        assert request["auth"] == f"Bearer {API_KEY}" and request["type"].startswith("application/json")
        assert body["to"] == [owner_email] and body["subject"] == "Нова книга в каталозі"
        assert body["from"].endswith("<onboarding@resend.dev>"), body["from"]
        html = body["html"]
        assert "Тест" in html and str(year) in html and "${" not in html
        assert ("Раритетне видання!" in html) == (year < 2000)
        assert f"comments?bookId={book['id']}" in html and re.search(r"\d{4}-\d{2}-\d{2} \d{2}:\d{2} UTC", html)
        dump(dump_dir, f"new-book-{year}.html", html)
        print(f"PASS лист про книгу {book['id']} (рік {year}) прийнято приймачем")

    received.clear()
    try:
        create_book(base, admin, "", 2001)
    except HTTPError as error:
        assert error.code == 400
    else:
        raise AssertionError("Порожню назву прийнято")
    assert not received
    print("PASS некоректна назва -> 400 без листа")

    mode["status"] = 403
    with create_book(base, admin, f"Збій листа {uuid4().hex[:8]}", 2005) as response:
        assert response.status == 201 and response.headers["X-Notification-Status"] == "failed"
    print("PASS відмова провайдера (403): книгу збережено, сповіщення позначено failed")

    email = f"smoke-{uuid4().hex[:8]}@example.test"
    password = "Smoke-Password-1"
    status, _ = register(base, email, password)
    assert status >= 500, f"Реєстрацію при відмові листа не відхилено ({status})"
    mode["status"] = 200
    print("PASS реєстрація відхилена, коли лист підтвердження не надіслано")

    received.clear()
    status, location = register(base, email, password)
    assert status == 302 and location.endswith("/login?registered"), (status, location)
    assert len(received) == 1 and received[0]["body"]["to"] == [email]
    assert received[0]["body"]["subject"] == "Підтвердження акаунту"
    dump(dump_dir, "verification.html", received[0]["body"]["html"])
    link = re.search(r'href="([^"]*/confirm\?code=[^"]+)"', received[0]["body"]["html"]).group(1)
    assert link.startswith(base), link
    print("PASS після повторної реєстрації лист підтвердження дійшов до приймача")

    _, path = login(base, email, password)
    assert path == "/login", "Непідтверджений акаунт увійшов"
    with urlopen(link, timeout=10) as confirmed:
        assert urlsplit(confirmed.geturl()).query == "confirmed"
    _, path = login(base, email, password)
    assert path == "/books", "Підтверджений акаунт не зміг увійти"
    print("PASS посилання з листа активувало акаунт, вхід працює")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8080, help="порт застосунку")
    parser.add_argument("--resend-port", type=int, default=18025, help="порт локального приймача Resend")
    parser.add_argument("--dump-dir", help="куди зберегти HTML отриманих листів")
    parser.add_argument("--owner-email", default=os.environ.get("APP_MAIL_ADMIN", "owner@example.test"))
    args = parser.parse_args()
    server = HTTPServer(("127.0.0.1", args.resend_port), FakeResend)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    try:
        verify(f"http://127.0.0.1:{args.port}", os.environ["LAB_ADMIN_EMAIL"], os.environ["LAB_ADMIN_PASSWORD"], args.owner_email, args.dump_dir)
    finally:
        server.shutdown()

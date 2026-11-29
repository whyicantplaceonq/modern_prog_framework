"""Integration check for a running local application and a Mailpit inbox."""
import argparse
import json
import re
import os
from http.cookiejar import CookieJar
from html.parser import HTMLParser
from email import policy
from email.parser import BytesParser
from html import escape
from urllib.error import HTTPError
from urllib.parse import urlencode, urlsplit
from urllib.request import HTTPCookieProcessor, Request, build_opener, urlopen
from uuid import uuid4


def read_json(url):
    with urlopen(url, timeout=10) as response:
        return json.load(response)


class CsrfForm(HTMLParser):
    token = None

    def handle_starttag(self, tag, attrs):
        fields = dict(attrs)
        if tag == "input" and fields.get("name") == "_csrf":
            self.token = fields.get("value")


def form_token(session, url):
    parser = CsrfForm()
    with session.open(url, timeout=10) as response:
        parser.feed(response.read().decode("utf-8"))
    assert parser.token, "No CSRF token in form"
    return parser.token


def admin_session(base):
    session = build_opener(HTTPCookieProcessor(CookieJar()))
    token = form_token(session, base + "/login")
    data = urlencode({"username": os.environ["LAB_ADMIN_EMAIL"], "password": os.environ["LAB_ADMIN_PASSWORD"],
                      "_csrf": token}).encode()
    with session.open(Request(base + "/login", data=data), timeout=10) as response:
        assert urlsplit(response.geturl()).path == "/books", "Admin login failed"
    return session, form_token(session, base + "/books/add")


def create(base, title, year, session, csrf):
    payload = json.dumps({"title": title, "author": "Тест", "pubYear": year}).encode()
    return session.open(Request(base + "/api/books", data=payload,
                           headers={"Content-Type": "application/json", "X-CSRF-TOKEN": csrf}), timeout=10)


def find_delivery(inbox, title):
    for item in read_json(inbox + "/api/v1/messages")["messages"]:
        with urlopen(inbox + "/api/v1/message/" + item["ID"] + "/raw", timeout=5) as response:
            message = BytesParser(policy=policy.default).parse(response)
        body = message.get_body(preferencelist=("html",))
        if body and escape(title) in body.get_content():
            return message, body
    raise AssertionError("The local inbox has no HTML message for this book")


def verify(app, inbox):
    session, csrf = admin_session(app)
    for year in (1999, 2000):
        title = f"Контроль & {year} {uuid4().hex[:8]}"
        with create(app, title, year, session, csrf) as response:
            assert response.status == 201 and response.headers["X-Notification-Status"] == "sent"
            book = json.load(response)
            with session.open(app + response.headers["Location"], timeout=10) as stored:
                assert json.load(stored)["book"] == book
        message, body = find_delivery(inbox, title)
        html = body.get_content()
        assert str(message["Subject"]) == "Нова книга в каталозі"
        assert str(message["To"]) == "reader@example.test"
        assert str(message["From"]) == "catalog@example.test"
        assert body.get_content_charset() == "utf-8"
        assert "Тест" in html and str(year) in html
        assert ("Раритетне видання!" in html) == (year < 2000)
        assert re.search(r"\d{4}-\d{2}-\d{2} \d{2}:\d{2} UTC", html)
        assert f"comments?bookId={book['id']}" in html and "BookApp" in html
        assert "<img" in html and "style=" in html and "${" not in html
        image_url = re.search(r'<img\s+src="([^"]+)"', html).group(1)
        if urlsplit(image_url).hostname in {"localhost", "127.0.0.1", "::1"}:
            with urlopen(image_url, timeout=5) as image:
                assert image.headers.get_content_type().startswith("image/")
                assert len(image.read()) > 0
        print(f"PASS SMTP, HTML MIME and stored book {book['id']}, publication year {year}")
    before = read_json(inbox + "/api/v1/messages")["total"]
    try:
        create(app, "", 2001, session, csrf)
    except HTTPError as error:
        assert error.code == 400
    else:
        raise AssertionError("Empty title was accepted")
    assert read_json(inbox + "/api/v1/messages")["total"] == before
    print("PASS invalid title returned 400 without sending mail")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8080)
    parser.add_argument("--inbox-port", type=int, default=8025)
    args = parser.parse_args()
    verify(f"http://127.0.0.1:{args.port}", f"http://127.0.0.1:{args.inbox_port}")

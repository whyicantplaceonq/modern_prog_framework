"""Integration check for a running local application and a Mailpit inbox."""
import argparse
import json
import re
from email import policy
from email.parser import BytesParser
from html import escape
from urllib.error import HTTPError
from urllib.parse import urlsplit
from urllib.request import Request, urlopen
from uuid import uuid4


def read_json(url):
    with urlopen(url, timeout=10) as response:
        return json.load(response)


def create(base, title, year):
    payload = json.dumps({"title": title, "author": "Тест", "pubYear": year}).encode()
    return urlopen(Request(base + "/api/books", data=payload,
                           headers={"Content-Type": "application/json"}), timeout=10)


def find_delivery(inbox, title):
    for item in read_json(inbox + "/api/v1/messages")["messages"]:
        with urlopen(inbox + "/api/v1/message/" + item["ID"] + "/raw", timeout=5) as response:
            message = BytesParser(policy=policy.default).parse(response)
        body = message.get_body(preferencelist=("html",))
        if body and escape(title) in body.get_content():
            return message, body
    raise AssertionError("The local inbox has no HTML message for this book")


def verify(app, inbox):
    for year in (1999, 2000):
        title = f"Контроль & {year} {uuid4().hex[:8]}"
        with create(app, title, year) as response:
            assert response.status == 201 and response.headers["X-Notification-Status"] == "sent"
            book = json.load(response)
            assert read_json(app + response.headers["Location"])["book"] == book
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
        create(app, "", 2001)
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

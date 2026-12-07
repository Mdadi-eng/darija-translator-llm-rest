#!/usr/bin/env python3
"""Python client for the Darija Translator REST service (HTTP Basic auth)."""
import argparse
import os
import sys

import requests


def translate(text, base_url, user, password, source="auto", script="arabic", timeout=40):
    resp = requests.post(
        f"{base_url.rstrip('/')}/translate",
        json={"text": text, "sourceLanguage": source, "script": script},
        auth=(user, password),
        timeout=timeout,
    )
    if resp.status_code == 401:
        raise RuntimeError("Authentication failed (HTTP 401) - check --user / --password")
    try:
        data = resp.json()
    except ValueError:
        data = {}
    if not resp.ok:
        raise RuntimeError(data.get("error", f"HTTP {resp.status_code}"))
    return data["translation"]


def main():
    p = argparse.ArgumentParser(description="Translate text to Moroccan Arabic (Darija)")
    p.add_argument("text", nargs="*", help="text to translate (omit for interactive mode)")
    p.add_argument("--url", default=os.getenv("TRANSLATOR_URL", "http://localhost:8080/api"))
    p.add_argument("--user", default=os.getenv("API_USER", "admin"))
    p.add_argument("--password", default=os.getenv("API_PASSWORD", "admin123"))
    p.add_argument("--source", default="auto", help="source language (default: auto-detect)")
    p.add_argument("--script", choices=["arabic", "latin"], default="arabic")
    a = p.parse_args()

    def run(t):
        try:
            print(translate(t, a.url, a.user, a.password, a.source, a.script))
        except (RuntimeError, requests.RequestException) as e:
            print(f"Error: {e}", file=sys.stderr)

    if a.text:
        run(" ".join(a.text))
        return
    print("Darija Translator - type text and press Enter (empty line or Ctrl+C to quit)")
    try:
        while True:
            line = input("> ").strip()
            if not line:
                break
            run(line)
    except (KeyboardInterrupt, EOFError):
        print()


if __name__ == "__main__":
    main()

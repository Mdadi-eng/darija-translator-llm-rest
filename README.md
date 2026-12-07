# LLM-powered RESTful Web Service - English → Moroccan Arabic (Darija)

Mini Project 2 - Java RESTful web service (`TranslatorResource.translate()`) backed by Google Gemini, secured with HTTP Basic authentication, with four clients: Chrome extension (Manifest V3 + side panel), PHP, Python and React Native.

| Folder | Content |
|---|---|
| `translator-service/` | Maven project - Jakarta RESTful Web Services (Jersey) on embedded Grizzly |
| `chrome-extension/` | Manifest V3 extension using `chrome.sidePanel` + context menu |
| `php-client/` | PHP web client (cURL) |
| `python-client/` | Python CLI client (`requests`) |
| `mobile-app/` | React Native (Expo) app |
| `docs/` | UML (PlantUML + Mermaid) and Postman collection |

## Features
- `POST /api/translate` (and `GET ?text=`) → Darija translation by an LLM (Gemini, model configurable).
- Output in **Arabic script** or **Latin/Arabizi**; source language auto-detected or specified.
- **Basic authentication** implemented as a Jakarta REST `ContainerRequestFilter` that installs a `SecurityContext`; the resource is protected with `@RolesAllowed("translator")`. Constant-time credential comparison; `401` + `WWW-Authenticate` on failure.
- **Embedded container** (Grizzly) - no application server needed.
- Chrome extension: right-click selected text → *Translate to Darija* → side panel opens, selected text is copied/pasted automatically and translated.
- Extras: **read aloud** (text-to-speech), **voice-to-voice** translation (speech recognition → translation → speech), copy button, configurable server settings.

## 1. Run the REST service
Requirements: JDK 17+, Maven 3.9+, a free Gemini API key (https://aistudio.google.com/apikey).

```bash
cd translator-service
export GEMINI_API_KEY=your_key            # Windows PowerShell: $env:GEMINI_API_KEY="your_key"
export API_USER=admin API_PASSWORD=admin123   # optional (these are the defaults)
# optional: GEMINI_MODEL (default gemini-2.5-flash), PORT (default 8080)
mvn clean package
java -jar target/darija-translator-service.jar
# or during development: mvn exec:java
```
Service base URL: `http://localhost:8080/api`

### Test with cURL
```bash
curl http://localhost:8080/api/health
curl -u admin:admin123 -H "Content-Type: application/json" \
     -d '{"text":"Hello, how are you today?","sourceLanguage":"English","script":"arabic"}' \
     http://localhost:8080/api/translate
curl -u admin:admin123 "http://localhost:8080/api/translate?text=Good%20morning&script=latin"
curl -i -d '{"text":"Hello"}' -H "Content-Type: application/json" http://localhost:8080/api/translate   # 401
```
Response: `{"translation":"...","sourceLanguage":"English","targetLanguage":"Moroccan Arabic (Darija)","script":"arabic","model":"gemini-2.5-flash"}`

A Postman collection is in `docs/Darija-Translator.postman_collection.json`. Unit tests: `mvn test`.

| Status | Meaning |
|---|---|
| 200 | translation returned |
| 400 | missing / too long (>5000 chars) text |
| 401 | missing or invalid credentials |
| 502 | LLM unreachable / API key missing / answer blocked |

## 2. Chrome extension
1. Open `chrome://extensions`, enable *Developer mode* → *Load unpacked* → select `chrome-extension/` (Chrome 116+).
2. Select text on any page → right-click → **Translate to Darija**. The side panel opens with the text pasted and translated. The toolbar icon also opens the panel.
3. Server URL and credentials can be changed under *Server settings* (defaults match the service).
4. 🔊 reads the result aloud (needs an Arabic voice installed in the OS); 🎤 does voice-to-voice translation.

## 3. PHP client
```bash
cd php-client
php -S localhost:8000      # requires PHP 8+ with the curl extension
```
Open http://localhost:8000. Override with env vars `TRANSLATOR_URL`, `API_USER`, `API_PASSWORD`.

## 4. Python client
```bash
cd python-client
pip install -r requirements.txt
python translate_cli.py "Hello, how are you?"        # one-shot
python translate_cli.py --script latin                # interactive mode
```

## 5. Mobile app (React Native / Expo)
```bash
cd mobile-app
npm install
npx expo install --fix      # aligns package versions with the installed Expo SDK
npx expo start              # press "a" for Android emulator or scan the QR with Expo Go
```
Edit `config.js`: Android emulator uses `10.0.2.2`; on a real phone use your computer's LAN IP (e.g. `http://192.168.1.20:8080/api`).

## Architecture
See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) (class, deployment, sequence and use-case diagrams; PlantUML sources in `docs/uml/`).

## Security notes
Basic auth sends credentials in every request - use HTTPS (reverse proxy) outside local development and change the default `API_PASSWORD`. The Gemini key stays on the server and is never exposed to clients.

## Links
- Demo video: _add link_
- Technical post (optional): _add link_

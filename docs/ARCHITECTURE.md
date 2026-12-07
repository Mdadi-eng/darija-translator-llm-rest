# Technical Architecture

PlantUML sources are in [`uml/`](uml/). The same diagrams are rendered below with Mermaid (GitHub displays them).

## Class diagram
```mermaid
classDiagram
  class Main { +main(args) }
  class AppConfig { +AppConfig() }
  class Config { +port() +geminiApiKey() +geminiModel() +authUser() +authPassword() }
  class TranslatorResource { +translate(TranslationRequest) Response +translateGet(text, source, script) Response }
  class HealthResource { +health() Map }
  class BasicAuthFilter { +filter(ctx) +parseCredentials(header)$ String[] }
  class CorsFilter { +filter(req,res) }
  class GeminiService { +translate(text, source, script) String +extractText(json)$ String +normalizeScript(s)$ String }
  class GeminiException
  class TranslationRequest { <<record>> text, sourceLanguage, script }
  class TranslationResponse { <<record>> translation, sourceLanguage, targetLanguage, script, model }
  class ErrorResponse { <<record>> error }
  Exception <|-- GeminiException
  Main --> AppConfig
  AppConfig ..> TranslatorResource : registers
  AppConfig ..> HealthResource : registers
  AppConfig ..> BasicAuthFilter : registers
  AppConfig ..> CorsFilter : registers
  TranslatorResource --> GeminiService
  TranslatorResource ..> TranslationRequest
  TranslatorResource ..> TranslationResponse
  TranslatorResource ..> ErrorResponse
  GeminiService ..> Config
  GeminiService ..> GeminiException
  BasicAuthFilter ..> Config
```

## Deployment diagram
```mermaid
flowchart LR
  subgraph Clients
    EXT["Chrome extension (MV3)<br/>side panel + context menu"]
    RN["React Native app (Expo)"]
    PHP["PHP client (index.php)"]
    PY["Python CLI client"]
  end
  subgraph Server["Application server (JVM 17)"]
    SVC["Jersey / Jakarta REST on embedded Grizzly<br/>/api/translate (Basic auth)"]
  end
  GEM[("Google Gemini API")]
  EXT -- "HTTP/JSON + Basic" --> SVC
  RN -- "HTTP/JSON + Basic" --> SVC
  PHP -- "HTTP/JSON + Basic" --> SVC
  PY -- "HTTP/JSON + Basic" --> SVC
  SVC -- "HTTPS generateContent" --> GEM
```

## Sequence diagram
```mermaid
sequenceDiagram
  actor U as User
  participant E as Chrome Extension
  participant F as BasicAuthFilter
  participant R as TranslatorResource
  participant G as GeminiService
  participant L as Gemini API
  U->>E: select text, right-click "Translate to Darija"
  E->>E: open side panel, copy & paste selection
  E->>F: POST /api/translate (Authorization: Basic)
  alt invalid credentials
    F-->>E: 401 Unauthorized
  else valid
    F->>R: request (role translator)
    R->>G: translate(text, source, script)
    G->>L: POST generateContent
    L-->>G: candidates[0].content
    G-->>R: Darija text
    R-->>E: 200 {"translation": "..."}
  end
  E-->>U: translation (+ read aloud)
```

## Use case diagram
```mermaid
flowchart LR
  User((User)) --> U1[Translate selected web text]
  User --> U2[Translate typed text]
  User --> U3[Voice-to-voice translation]
  User --> U4[Read translation aloud]
  U1 -. include .-> U5[Authenticate - Basic]
  U2 -. include .-> U5
  U3 -. extend .-> U2
  U2 --> LLM((Gemini LLM))
```

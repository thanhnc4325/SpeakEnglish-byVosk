# SpeakUp Quarkus Server

Backend API for the JavaFX SpeakUp client.

## Run

```powershell
cd server-quarkus
mvn quarkus:dev
```

The JavaFX client already points to:

```text
http://localhost:8080/api
```

## Demo accounts

```text
admin / 111
thanh / 1
khang / 1
```

These accounts are loaded from the existing SQLite database.

## SQLite database

The server uses:

```text
../speakup.db
```

Configured in:

```properties
speakup.database.url=jdbc:sqlite:../speakup.db
```

Expected `users` table:

```sql
CREATE TABLE users (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT UNIQUE NOT NULL,
  email TEXT NOT NULL,
  password TEXT NOT NULL,
  xp INTEGER DEFAULT 0
);
```

Roadmap data is stored in:

```sql
CREATE TABLE roadmap_levels (
  level INTEGER PRIMARY KEY,
  title TEXT NOT NULL,
  description TEXT NOT NULL,
  color TEXT NOT NULL,
  lessons_json TEXT NOT NULL DEFAULT '[]'
);
```

## Main endpoints

```text
POST /api/auth/login
GET  /api/full-stats
GET  /api/users
POST /api/users
GET  /api/videos
GET  /api/speaking-topics
GET  /api/roadmap
POST /api/analyze-audio
```

Create a user:

```http
POST /api/users
Content-Type: application/json
```

```json
{
  "username": "nam",
  "email": "nam@gmail.com",
  "password": "123",
  "xp": 0
}
```

`/api/analyze-audio` uses Vosk. By default the model path is:

```text
../models/vosk-model-gigaspeech
```

When running from the repository root, the server also checks:

```text
models/vosk-model-gigaspeech
```

You can override the model path in `src/main/resources/application.properties`:

```properties
speakup.vosk.model-path=../models/vosk-model-gigaspeech
```

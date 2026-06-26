# SpeakUp 5.4 Microservice Architecture

Tai lieu nay mo ta cach SpeakUp 5.4 ap dung kien truc Microservice theo khung IT6024.

## 1. Bounded Context

SpeakUp duoc tach thanh cac bounded context doc lap:

- `speakup-auth-service` chay cong `8081`: dang nhap, tai khoan, ho so, ngon ngu, phan quyen va notification.
- `speakup-learning-service` chay cong `8082`: roadmap, speaking topics, story videos, thong ke hoc tap, Gemini AI va phan tich audio.
- `speakup-gateway` chay cong `8080`: diem vao duy nhat cho JavaFX client.

Trong giai do demo, hai service van dung chung SQLite `speakup.db` de giu on dinh du lieu va khong pha cac man hinh JavaFX hien co. Khi mo rong dung DDD nghiem ngat hon, moi service nen tach database/schema rieng.

## 2. API Gateway Pattern

JavaFX chi goi:

```text
http://localhost:8080/api
```

Gateway route request theo path:

- `/api/auth/**`, `/api/users/**`, `/api/me`, `/api/notifications/**` -> `speakup-auth-service:8081`
- `/api/videos`, `/api/speaking-topics`, `/api/roadmap`, `/api/full-stats`, `/api/ai/**`, `/api/analyze-audio` -> `speakup-learning-service:8082`

Gateway giup client khong can biet dia chi cua tung service rieng le.

## 3. Clean Architecture Huong Toi

Hien tai project da tach cac lop:

- Resource/API layer: `AppResource`
- Application/service layer: `UserService`, `ContentService`, `AiService`, `AudioAnalysisService`
- Infrastructure layer: `DatabaseService`, `GeminiClient`, SQLite, Vosk
- DTO layer: `dto/*`, `ai/AiDtos`

Huong cai tien tiep theo la dua business rules thuan Java vao package domain/application rieng, de logic cham diem, XP va tien do khong phu thuoc truc tiep vao Quarkus hay SQLite.

## 4. Reactive Quarkus Huong Toi

Quarkus khong bat buoc reactive toan bo. SpeakUp nen dung reactive o cac tac vu I/O ton thoi gian:

- Goi Gemini API.
- Xu ly phan tich audio.
- Stream thong bao hoc vien.
- Consumer event khi co message broker.

Khi can nang cap, cac endpoint nay co the tra ve `Uni<T>` cua Mutiny thay vi object dong bo.

## 5. Message Broker Huong Toi

Phien ban sau co the them Kafka/RabbitMQ cho cac event:

- `UserRegisteredEvent`
- `LessonCompletedEvent`
- `SpeakingAnalyzedEvent`
- `UserXpUpdatedEvent`

Vi du: learning service phat `LessonCompletedEvent`, account/statistics service nhan event de cap nhat XP va bang xep hang.

# SpeakUp54 - Huong Dan Chay Du An

## 1. Yeu Cau Moi Truong

- Java JDK 17 tro len
- Maven
- Windows PowerShell
- Ket noi internet neu muon dung Gemini AI that

## 2. Chay Theo Kien Truc Microservice

Mo 3 cua so PowerShell rieng va chay lan luot:

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-auth-service
mvn quarkus:dev
```

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-learning-service
mvn quarkus:dev
```

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-gateway
mvn quarkus:dev
```

Cong mac dinh:

- Gateway: `http://localhost:8080`
- Auth Service: `http://localhost:8081`
- Learning Service: `http://localhost:8082`

JavaFX mac dinh goi `http://localhost:8080/api`, nen request se di qua Gateway.

Neu muon chay kieu package on dinh de demo, build truoc:

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-auth-service
mvn -DskipTests package

cd D:\JAVA_NC\SpeakUp54\speakup-learning-service
mvn -DskipTests package

cd D:\JAVA_NC\SpeakUp54\speakup-gateway
mvn -DskipTests package
```

Sau do chay moi lenh trong mot cua so PowerShell rieng:

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-auth-service
java -jar target\quarkus-app\quarkus-run.jar
```

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-learning-service
java -jar target\quarkus-app\quarkus-run.jar
```

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-gateway
java -jar target\quarkus-app\quarkus-run.jar
```

## 3. Chay Server Quarkus Kieu Cu

Mo PowerShell va chay:

```powershell
cd D:\JAVA_NC\SpeakUp54\server-quarkus
mvn quarkus:dev
```

Khi thay dong sau la server da chay thanh cong:

```text
Listening on: http://0.0.0.0:8080
```

## 4. Chay App JavaFX

Mo PowerShell khac va chay:

```powershell
cd D:\JAVA_NC\SpeakUp54
mvn javafx:run
```

Co the doi API endpoint bang bien moi truong:

```powershell
$env:SPEAKUP_API_BASE_URL="http://localhost:8080/api"
```

## 5. Cau Hinh Gemini AI

Ung dung co tich hop Gemini cho bong bong AI hoc vien. De dung Gemini that, can cau hinh API key truoc khi chay server.

Trong PowerShell, chay:

```powershell
$env:GEMINI_API_KEY="YOUR_GEMINI_API_KEY"
$env:GEMINI_MODEL="gemini-2.5-flash"
```

Sau do chay server trong cung cua so PowerShell:

```powershell
cd D:\JAVA_NC\SpeakUp54\speakup-learning-service
mvn quarkus:dev
```

Khong nen luu API key truc tiep vao code Java hoac commit len GitHub.

## 6. Neu Khong Co Gemini API Key

Neu khong cau hinh `GEMINI_API_KEY`, ung dung van chay binh thuong.

Bong bong AI se dung che do fallback noi bo dua tren du lieu hoc tap trong database:

- Level
- XP
- tien do hoc tap
- hoat dong 7 ngay
- diem speaking
- diem reading/stories
- roadmap

Viec nay giup du an van demo duoc tren may truong ke ca khi khong co API key hoac khong co mang.

## 7. Tai Khoan Mau

Tai khoan admin:

```text
username: admin
password: 111
```

Tai khoan hoc vien mau:

```text
username: student
password: 123456
```

## 8. Du Lieu Database

Database SQLite nam tai:

```text
speakup.db
```

Trong ban microservice demo, `speakup-auth-service` va `speakup-learning-service` cung doc/cap nhat database nay de giu on dinh du lieu. Khi mo rong dung DDD nghiem ngat, moi service nen co database/schema rieng.

Ban nop hien tai dung SQLite Embedded de de chay tren may truong, khong can cai MySQL. Trong trang Admin > Cau hinh he thong, muc Database engine hien thi `SQLite Embedded (speakup.db)`.

MySQL duoc trinh bay la huong mo rong sau nay. Neu muon demo theo mo hinh trien khai lon hon, co the them cau hinh `db.type=mysql`, `db.url`, `db.username`, `db.password`, nhung ban nop mac dinh van nen giu SQLite de tranh loi moi truong.

## 9. Cac Chuc Nang Chinh

- Dang nhap/dang ky hoc vien
- Trang hoc vien: Dashboard, Roadmap, Speaking, Stories, Stats, Profile
- Nhiem vu hang ngay
- Luu tien do hoc tap theo tung user
- Thong ke hoat dong 7 ngay theo tung user
- Bong bong AI hoc tap ca nhan
- Trang admin quan ly user
- Trang admin quan ly roadmap, speaking, reading/stories
- Gui thong bao tu admin den tung user hoac tat ca user
- Thung rac va khoi phuc user/bai hoc

## 10. Luu Y Khi Nop Bai

- Khong nop API key that trong source code.
- Neu can demo Gemini that, nhap API key bang PowerShell truoc khi chay server.
- Neu khong co API key, AI fallback van hoat dong nen app khong bi loi.
- Nen chay server truoc, sau do moi chay app JavaFX.

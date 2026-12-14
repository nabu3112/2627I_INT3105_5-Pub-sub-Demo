# Bài tập Publisher–Subscriber bằng Java + MySQL

Project Java 17 + Maven. Có 4 chương trình theo đề (Đăng ký, Email, Học phí, Thời khóa biểu) và thêm `StatisticsSubscriber` để minh họa câu hỏi 4.

## 1. Khởi động RabbitMQ và MySQL

Trong thư mục project:

```powershell
docker compose up -d
```

RabbitMQ Management UI: <http://localhost:15672> (user `guest`, password `guest`).

Các bảng được Java tự tạo khi chương trình kết nối lần đầu. Dữ liệu giữ trong volume Docker `mysql-data`.

## 2. Mở subscriber

Mở subcriber cho từng queue

- Lệnh mở Email subcriber
```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.EmailSubscriber'
```
- Lệnh mở Tuition Subscriber
```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.TuitionSubscriber'
```
- Lệnh mở Timetable Subscriber
```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.TimetableSubscriber'
```

- Câu 4 mở thêm subcriber chung cho cả ba queue

```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.StatisticsSubscriber'
```

## 3. Gửi thông báo đăng ký

```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.RegistrationPublisher' '-Dexec.args=new SV001 IT101 3'
```

Lệnh trả về `eventId`. Có thể đăng ký thêm môn bằng lệnh `new` với mã môn khác. Liệt kê thông báo đã lưu:

```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.RegistrationPublisher' '-Dexec.args=list'
```

Gửi lại một thông báo cũ bằng chính `eventId` đó:

```powershell
mvn -q exec:java '-Dexec.mainClass=vn.edu.pubsub.RegistrationPublisher' '-Dexec.args=replay 00000000-0000-0000-0000-000000000000'
```

Thay UUID mẫu bằng `eventId` nhận được từ lệnh `new` hoặc `list`.

## 4. Cấu hình

- RabbitMQ mặc định: `localhost:5672`, user/password `guest`/`guest`; có thể đổi bằng biến `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`.
- MySQL mặc định: `localhost:3306`, database `pubsub`, user/password `root`/`root`; có thể đổi bằng các biến `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`.
- Đơn giá học phí mặc định: `500000` đồng/tín chỉ. Có thể đặt biến môi trường `TUITION_PER_CREDIT` trước khi chạy subscriber Học phí.

## 5. Thiết kế và lưu ý

- Publisher gửi lên exchange `dang-ky` kiểu `fanout`.
- Mỗi subscriber dùng một queue riêng: `queue-email`, `queue-hoc-phi`, `queue-thoi-khoa-bieu`, và queue tùy chọn `queue-thong-ke`.
- Queue được khai báo durable, message được publish persistent, consumer dùng manual ack sau khi xử lý.
- Học phí lưu `eventId` và khoản thu trong cùng transaction MySQL; gửi lặp cùng ID sẽ không cộng tiền lần hai.
- Payload dùng định dạng đơn giản `eventId|maSinhVien|maMon|soTinChi`; các trường mã không được chứa ký tự `|`.
- Mọi subscriber dùng chung database MySQL `pubsub` để dễ quan sát bài tập trên một máy. Đây là cách đơn giản cho demo lớp học.

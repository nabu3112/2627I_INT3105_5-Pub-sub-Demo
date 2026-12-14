# Trả lời câu hỏi và minh chứng

## Hệ thống khởi động thành công

Docker khởi động các container phục vụ bài tập.

![RabbitMQ và MySQL đang chạy trong Docker](images/KhoiDong1.png)

Giao diện RabbitMQ xác nhận broker hoạt động.

![RabbitMQ Management UI](images/KhoiDong2.png)

## Câu 1

Email, Học phí và Thời khóa biểu đều nhận được thông báo đăng ký qua các queue riêng cùng bind vào exchange fanout.

Publisher gửi thông báo đăng ký môn.

![Publisher gửi đăng ký](images/Q1Gui.png)

Queue Email nhận thông báo.

![Queue Email](images/Q1EmailQueue.png)

Queue Học phí nhận thông báo.

![Queue Học phí](images/Q1QueueHocPhi.png)

Queue Thời khóa biểu nhận thông báo.

![Queue Thời khóa biểu](images/Q1QueueTKB.png)

## Câu 2

Khi cả ba chương trình cùng đọc một queue, mỗi message chỉ được một chương trình nhận, không được phát cho cả ba.

Kết quả chạy thử các subscriber dùng chung queue.

![Thử nghiệm các subscriber dùng chung queue](images/Q2Gui.png)

Queue Email trong thử nghiệm câu 2.

![Queue Email trong thử nghiệm câu 2](images/Q2EmailQueue.png)

Queue Học phí trong thử nghiệm câu 2.

![Queue Học phí trong thử nghiệm câu 2](images/Q2QueueHocPhi.png)

Queue Thời khóa biểu trong thử nghiệm câu 2.

![Queue Thời khóa biểu trong thử nghiệm câu 2](images/Q2QueueTKB.png)

## Câu 3

Học phí nhận lại được các message khi chạy lại vì queue durable giữ message persistent trong lúc subscriber tắt; manual ack xác nhận sau xử lý.

Queue Học phí khi subscriber tắt.

![Queue Học phí khi subscriber tắt](images/Q3xacnhan.png)

Các message đang chờ được xử lý.

![Số message chờ trong queue](images/Q3ready.png)

Học phí nhận và xử lý message sau khi chạy lại.

![Học phí xử lý message sau khi bật lại](images/Q3QueueHocPhi.png)

## Câu 4

Khi thêm hêm chương trình thống kê sĩ số từng môn, không cần sửa publisher. Thêm subscriber Thống kê với queue riêng bind vào exchange `dang-ky` là nhận được sự kiện.

Publisher gửi sự kiện mà không cần thay đổi.

![Publisher gửi sự kiện câu 4](images/Q4Gui.png)

Subscriber Thống kê nhận sự kiện đăng ký.

![Subscriber Thống kê nhận sự kiện](images/Q4Thongke.png)

## Câu 5

Gửi lại cùng `eventId` không làm cộng học phí lần hai. Học phí kiểm tra ID đã xử lý trong MySQL và bỏ qua event trùng.

Gửi thông báo lần đầu.

![Thông báo gửi lần đầu](images/Q5GuiLanDau.png)

Gửi lại thông báo với cùng eventId.

![Gửi lại thông báo trùng](images/Q5GuiTrung.png)

Queue Học phí sau khi nhận thông báo gửi lại.

![Queue Học phí sau khi gửi trùng](images/Q5QueueHocPhi.png)
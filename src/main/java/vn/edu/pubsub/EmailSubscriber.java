package vn.edu.pubsub;

public final class EmailSubscriber {
    private EmailSubscriber() {}

    public static void main(String[] args) throws Exception {
        RabbitSupport.consume("queue-email", event -> {
            if (Database.markEmailOnce(event.eventId())) {
                System.out.printf("Đã gửi email cho SV %s: đăng ký môn %s (%d tín chỉ)%n",
                        event.studentId(), event.courseId(), event.credits());
            } else {
                System.out.println("Bỏ qua thông báo email trùng: " + event.eventId());
            }
        });
    }
}

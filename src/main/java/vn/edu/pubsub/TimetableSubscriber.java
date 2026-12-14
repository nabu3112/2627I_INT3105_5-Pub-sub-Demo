package vn.edu.pubsub;

public final class TimetableSubscriber {
    private TimetableSubscriber() {}

    public static void main(String[] args) throws Exception {
        RabbitSupport.consume("queue-thoi-khoa-bieu", event -> {
            boolean added = Database.addToTimetableOnce(event);
            System.out.printf("TKB SV %s %s môn %s. Danh sách môn: %s%n",
                    event.studentId(), added ? "đã thêm" : "đã có", event.courseId(),
                    Database.timetable(event.studentId()));
        });
    }
}

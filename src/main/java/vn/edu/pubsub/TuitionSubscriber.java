package vn.edu.pubsub;

public final class TuitionSubscriber {
    private TuitionSubscriber() {}

    public static void main(String[] args) throws Exception {
        long unitPrice = Long.parseLong(System.getenv().getOrDefault("TUITION_PER_CREDIT", "500000"));
        RabbitSupport.consume("queue-hoc-phi", event -> {
            boolean firstTime = Database.applyTuitionOnce(event, unitPrice);
            long total = Database.tuitionTotal(event.studentId());
            if (firstTime) {
                long charge = Math.multiplyExact((long) event.credits(), unitPrice);
                System.out.printf("Học phí SV %s: %s × %d = %,d đồng; tổng hiện tại: %,d đồng%n",
                        event.studentId(), event.courseId(), event.credits(), charge, total);
            } else {
                System.out.printf("Bỏ qua event trùng %s; tổng học phí SV %s vẫn là %,d đồng%n",
                        event.eventId(), event.studentId(), total);
            }
        });
    }
}

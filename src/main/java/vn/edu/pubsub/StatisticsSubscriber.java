package vn.edu.pubsub;

public final class StatisticsSubscriber {
    private StatisticsSubscriber() {}

    public static void main(String[] args) throws Exception {
        RabbitSupport.consume("queue-thong-ke", event -> {
            Database.addStatisticsOnce(event);
            System.out.printf("Sĩ số môn %s: %d sinh viên%n",
                    event.courseId(), Database.studentCount(event.courseId()));
        });
    }
}

package vn.edu.pubsub;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import java.util.List;
import java.util.Optional;

public final class RegistrationPublisher {
    private RegistrationPublisher() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printHelp();
            return;
        }
        switch (args[0].toLowerCase()) {
            case "new" -> publishNew(args);
            case "replay" -> replay(args);
            case "list" -> list();
            default -> printHelp();
        }
    }

    private static void publishNew(String[] args) throws Exception {
        if (args.length != 4) {
            printHelp();
            return;
        }
        EventMessage event = EventMessage.create(args[1], args[2], Integer.parseInt(args[3]));
        Database.saveRegistration(event);
        publish(event);
        System.out.println("Đã gửi: " + describe(event));
    }

    private static void replay(String[] args) throws Exception {
        if (args.length != 2) {
            printHelp();
            return;
        }
        Optional<EventMessage> event = Database.findRegistration(args[1]);
        if (event.isEmpty()) {
            System.err.println("Không tìm thấy eventId: " + args[1]);
            return;
        }
        publish(event.get());
        System.out.println("Đã gửi lại: " + describe(event.get()));
    }

    private static void publish(EventMessage event) throws Exception {
        try (Connection connection = RabbitSupport.connect(); Channel channel = connection.createChannel()) {
            RabbitSupport.publish(channel, event);
        }
    }

    private static void list() throws Exception {
        List<EventMessage> events = Database.listRegistrations();
        if (events.isEmpty()) System.out.println("Chưa có thông báo nào.");
        for (EventMessage event : events) System.out.println(describe(event));
    }

    private static String describe(EventMessage e) {
        return "eventId=" + e.eventId() + ", SV=" + e.studentId()
                + ", môn=" + e.courseId() + ", tín chỉ=" + e.credits();
    }

    private static void printHelp() {
        System.out.println("Lệnh:");
        System.out.println("  new <maSV> <maMon> <soTinChi>   tạo và gửi thông báo mới");
        System.out.println("  list                            liệt kê thông báo đã lưu");
        System.out.println("  replay <eventId>                gửi lại thông báo cũ với cùng eventId");
    }
}

package vn.edu.pubsub;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record EventMessage(String eventId, String studentId, String courseId, int credits) {
    public EventMessage {
        requireField("eventId", eventId);
        requireField("studentId", studentId);
        requireField("courseId", courseId);
        if (credits <= 0) {
            throw new IllegalArgumentException("Số tín chỉ phải lớn hơn 0.");
        }
    }

    public static EventMessage create(String studentId, String courseId, int credits) {
        return new EventMessage(UUID.randomUUID().toString(), studentId, courseId, credits);
    }

    public byte[] toBytes() {
        return (eventId + "|" + studentId + "|" + courseId + "|" + credits)
                .getBytes(StandardCharsets.UTF_8);
    }

    public static EventMessage fromBytes(byte[] body) {
        String[] fields = new String(body, StandardCharsets.UTF_8).split("\\|", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Message sai định dạng: cần 4 trường phân cách bằng '|'.");
        }
        return new EventMessage(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]));
    }

    private static void requireField(String name, String value) {
        if (value == null || value.isBlank() || value.contains("|")) {
            throw new IllegalArgumentException(name + " không được rỗng hoặc chứa ký tự '|'.");
        }
    }
}

package common;

public class Message {
    private String roomName;
    private String sender;
    private String content;

    // Constructor, getters, and setters
    public Message(String roomName, String sender, String content) {
        this.roomName = roomName;
        this.sender = sender;
        this.content = content;
    }

    // Example serialization for network transfer
    public String serialize() {
        return String.format("%s|%s|%s", roomName, sender, content);
    }

    public static Message deserialize(String data) {
        String[] parts = data.split("\\|", 3);
        return new Message(parts[0], parts[1], parts[2]);
    }
}
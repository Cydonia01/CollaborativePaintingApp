package edu.bogazici.collaborative_painting_app;

/**
 * Represents a message exchanged between the client and the server in the collaborative painting application.
 * Messages have a type (e.g., "PAINT", "JOIN"), content (e.g., pixel coordinates and color), and a Lamport timestamp.
 * This class provides methods for serializing and deserializing messages to/from a string format.
 */
public class Message {
    private final String type;
    private final String content;
    public long timestamp;

    /**
     * Constructs a new [Message] with a specified type and content.
     * The timestamp is initialized to 0 and is expected to be set by the client's Lamport clock.
     *
     * @param type The type of the message (e.g., "PAINT", "JOIN", "LEAVE").
     * @param content The content of the message (e.g., "row,col,#HEXCOLOR").
     */
    public Message(String type, String content) {
        this.type = type;
        this.content = content;
        this.timestamp = 0; // Will be set by client's Lamport clock
    }

    /**
     * Private constructor used internally for deserialization, including a timestamp.
     *
     * @param type The type of the message.
     * @param content The content of the message.
     * @param timestamp The Lamport timestamp of the message.
     */
    private Message(String type, String content, long timestamp) {
        this.type = type;
        this.content = content;
        this.timestamp = timestamp;
    }

    /**
     * Returns the type of the message.
     * @return The message type string.
     */
    public String getType() {
        return type;
    }

    /**
     * Returns the content of the message.
     * @return The message content string.
     */
    public String getContent() {
        return content;
    }

    /**
     * Returns the Lamport timestamp associated with this message.
     * @return The message's timestamp.
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * Sets the Lamport timestamp for this message.
     * @param timestamp The new timestamp value.
     */
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Serializes the [Message] object into a string format: "content|type|timestamp".
     * @return The serialized string representation of the message.
     */
    public String serialize() {
        return content + "|" + type + "|" + timestamp;
    }

    /**
     * Deserializes a string back into a [Message] object.
     * The expected format is "content|type|timestamp".
     *
     * @param data The string data to deserialize.
     * @return A new [Message] object parsed from the string.
     * @throws IllegalArgumentException if the data string format is invalid.
     */
    public static Message deserialize(String data) {
        String[] parts = data.split("\\|", 3);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid message format: " + data);
        }
        return new Message(
                parts[1],                    // type
                parts[0],                    // content
                Long.parseLong(parts[2])     // timestamp
        );
    }
}
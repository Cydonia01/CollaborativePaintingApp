package edu.bogazici.collaborative_painting_app;

import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * A TCP client for connecting to a server, sending [Message] objects, and receiving messages.
 * It operates on a separate thread for listening to incoming messages to avoid blocking the UI thread.
 */
public class TcpClient {

    private final String serverIp;
    private final int serverPort;
    private final MessageListener listener;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean isRunning;

    /**
     * Interface definition for a callback to be invoked when a message is received from the server.
     */
    public interface MessageListener {
        /**
         * Called when a new [Message] is received from the server.
         * @param message The [Message] object received.
         */
        void onMessageReceived(Message message);
    }

    /**
     * Constructs a new [TcpClient].
     *
     * @param serverIp The IP address of the TCP server.
     * @param serverPort The port number of the TCP server.
     * @param listener The [MessageListener] to handle incoming messages.
     */
    public TcpClient(String serverIp, int serverPort, MessageListener listener) {
        this.serverIp = serverIp;
        this.serverPort = serverPort;
        this.listener = listener;
    }

    /**
     * Establishes a connection to the TCP server.
     * This method should be called on a background thread.
     * It also starts a separate thread to continuously listen for incoming messages.
     * Sends a "JOIN" message to the server upon successful connection.
     */
    public void connect() {
        if (isRunning) return; // Prevent multiple connections
        try {
            // Establish connection and create streams
            socket = new Socket(serverIp, serverPort);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            isRunning = true;
            Log.d("TcpClient", "Connection established.");

            // Send JOIN message immediately after connecting
            Message joinMessage = new Message("JOIN", "");
            sendMessage(joinMessage);
            Log.d("TcpClient", "JOIN message sent");

            // Start the dedicated listener thread
            new Thread(this::startListening).start();

        } catch (IOException e) {
            Log.e("TcpClient", "Connection failed", e);
            // Ensure we cleanup if the initial connection fails
            disconnect();
        }
    }

    /**
     * Starts a continuous listening loop on a separate thread to receive messages from the server.
     * Messages are deserialized and passed to the registered [MessageListener].
     * The loop runs as long as [isRunning] is true and the connection is active.
     */
    private void startListening() {
        try {
            String line;
            while (isRunning && (line = in.readLine()) != null) {
                try {
                    Message message = Message.deserialize(line);
                    if (listener != null) {
                        listener.onMessageReceived(message);
                    }
                } catch (Exception e) {
                    Log.e("TcpClient", "Error processing message: " + line, e);
                }
            }
        } catch (IOException e) {
            if (isRunning) {
                Log.e("TcpClient", "Disconnected from server", e);
            }
        } finally {
            // When the loop exits (due to error or disconnect), cleanup happens here.
            disconnect();
        }
    }

    /**
     * Sends a [Message] object to the connected server.
     * The message is serialized to a JSON string and sent with a newline terminator.
     * This method should be called on a background thread.
     *
     * @param message The [Message] object to send.
     */
    public void sendMessage(Message message) {
        if (out != null && isRunning) {
            try {
                String serializedMessage = message.serialize();
                Log.d("TcpClient", "Sending message: " + serializedMessage);
                out.println(serializedMessage);
                out.flush(); // Force the buffered data to be sent immediately.
            } catch (Exception e) {
                Log.e("TcpClient", "Error sending message", e);
            }
        } else {
            Log.w("TcpClient", "Cannot send message, not connected.");
        }
    }

    /**
     * Disconnects from the TCP server and cleans up resources.
     * This method should be called on a background thread.
     * Sends a "LEAVE" message to the server before closing the connection.
     */
    public void disconnect() {
        if (!isRunning) return;
        isRunning = false;
        Log.d("TcpClient", "Disconnecting...");

        // Send LEAVE message before disconnecting to notify the server
        try {
            if (out != null) {
                Message leaveMessage = new Message("LEAVE", "");
                sendMessage(leaveMessage); // Attempt to send, but don't re-enter disconnect if sendMessage fails.
            }
        } catch (Exception e) {
            Log.e("TcpClient", "Error sending LEAVE message during disconnect", e);
        }

        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            Log.e("TcpClient", "Error closing socket", e);
        }

        // Nullify resources
        out = null;
        in = null;
        socket = null;
    }
}

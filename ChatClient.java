import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Chat Client Application
 * 
 * Connects to the chat server and allows real-time messaging
 * Features:
 * - Separate thread for reading server messages
 * - Console input for sending messages
 * - Clean disconnect handling
 */
public class ChatClient {
    private String host;
    private int port;
    private String userName;
    
    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }
    
    public void execute() {
        try (Socket socket = new Socket(host, port);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(
                      new InputStreamReader(socket.getInputStream()))) {
            
            Scanner scanner = new Scanner(System.in);
            
            // Start a separate thread to handle incoming messages from server
            ReadHandler readHandler = new ReadHandler(in);
            new Thread(readHandler).start();
            
            System.out.println("Connected to chat server. Start chatting!");
            System.out.println("Type '/quit' to exit");
            
            // Handle user input for sending messages
            while (true) {
                String message = scanner.nextLine();
                
                // Send message to server
                out.println(message);
                
                // Check for quit command
                if ("/quit".equalsIgnoreCase(message)) {
                    System.out.println("Disconnecting from chat server...");
                    break;
                }
            }
            
        } catch (UnknownHostException ex) {
            System.out.println("Server not found: " + ex.getMessage());
        } catch (IOException ex) {
            System.out.println("I/O Error: " + ex.getMessage());
        }
    }
    
    /**
     * ReadHandler class - Handles incoming messages from server in separate thread
     */
    private class ReadHandler implements Runnable {
        private BufferedReader in;
        
        public ReadHandler(BufferedReader in) {
            this.in = in;
        }
        
        @Override
        public void run() {
            try {
                String serverMessage;
                // Continuously read messages from server
                while ((serverMessage = in.readLine()) != null) {
                    System.out.println(serverMessage);
                }
            } catch (IOException ex) {
                System.out.println("Disconnected from server");
            }
        }
    }
    
    public static void main(String[] args) {
        // Default connection parameters
        String host = "localhost";
        int port = 8082;
        
        // Parse command line arguments if provided
        if (args.length >= 2) {
            host = args[0];
            port = Integer.parseInt(args[1]);
        }
        
        System.out.println("Connecting to chat server at " + host + ":" + port);
        
        ChatClient client = new ChatClient(host, port);
        client.execute();
    }
}
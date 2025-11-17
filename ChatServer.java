import java.io.*;
import java.net.*;
import.util.*;

/**
 * Multi-threaded Chat Server
 * 
 * This server allows multiple clients to connect and chat with each other
 * Features:
 * - Real-time broadcasting to all connected clients
 * - Client identification with usernames
 * - Thread-safe client management
 * - Graceful client disconnect handling
 */
public class ChatServer {
    // Server configuration
    private static final int PORT = 8082;
    // Thread-safe set to store all connected clients
    private static Set<ClientHandler> clients = Collections.synchronizedSet(new HashSet<>());
    
    public static void main(String[] args) {
        System.out.println("Starting Chat Server on port " + PORT + "...");
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Chat Server ready. Waiting for clients to connect...");
            
            // Accept incoming client connections
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + 
                                  clientSocket.getInetAddress().getHostAddress());
                
                // Create client handler and add to clients set
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                clients.add(clientHandler);
                clientHandler.start();
            }
        } catch (IOException e) {
            System.err.println("Chat Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Broadcast a message to all connected clients except the sender
     * @param message The message to broadcast
     * @param excludeClient The client to exclude from broadcasting (usually the sender)
     */
    public static void broadcast(String message, ClientHandler excludeClient) {
        // Synchronize access to clients set for thread safety
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client != excludeClient) {
                    client.sendMessage(message);
                }
            }
        }
    }
    
    /**
     * Remove a client from the clients set
     * @param client The client to remove
     */
    public static void removeClient(ClientHandler client) {
        synchronized (clients) {
            clients.remove(client);
            System.out.println("Client removed: " + client.getClientName());
        }
    }
    
    /**
     * ClientHandler class - Manages individual client connections
     */
    static class ClientHandler extends Thread {
        private Socket socket;
        private PrintWriter out;
        private String clientName;
        
        public ClientHandler(Socket socket) {
            this.socket = socket;
        }
        
        public String getClientName() {
            return clientName;
        }
        
        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(
                      new InputStreamReader(socket.getInputStream()))) {
                
                out = new PrintWriter(socket.getOutputStream(), true);
                
                // Get client username
                out.println("Welcome to the chat server! Please enter your name:");
                clientName = in.readLine();
                
                if (clientName == null || clientName.trim().isEmpty()) {
                    clientName = "Anonymous" + Thread.currentThread().getId();
                }
                
                System.out.println("Client identified as: " + clientName);
                
                // Welcome message and notify other clients
                out.println("Hello " + clientName + "! Type '/quit' to exit.");
                broadcast(clientName + " has joined the chat!", this);
                
                String clientMessage;
                // Handle client messages
                while ((clientMessage = in.readLine()) != null) {
                    System.out.println(clientName + ": " + clientMessage);
                    
                    // Check for quit command
                    if ("/quit".equalsIgnoreCase(clientMessage)) {
                        out.println("Goodbye!");
                        break;
                    }
                    
                    // Broadcast message to all other clients
                    broadcast(clientName + ": " + clientMessage, this);
                }
                
            } catch (IOException e) {
                System.err.println("Error with client " + clientName + ": " + e.getMessage());
            } finally {
                // Cleanup operations
                try {
                    socket.close();
                } catch (IOException e) {
                    System.err.println("Error closing socket for " + clientName);
                }
                
                // Remove client from active clients and notify others
                removeClient(this);
                broadcast(clientName + " has left the chat.", null);
                
                System.out.println("Client disconnected: " + clientName);
            }
        }
        
        /**
         * Send a message to this specific client
         * @param message The message to send
         */
        public void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            }
        }
    }
}
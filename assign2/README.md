# Distributed Chat System

A secure, concurrent chat system with AI integration, built with Java SE 21. Supports multiple chat rooms, user authentication, and AI-powered rooms via Ollama.

---

## Features

- **Secure Communication**: SSL/TLS encryption for client-server interactions.
- **User Authentication**: Register/login with username/password (SHA-256 hashed).
- **Room Management**:
  - Create/join/leave rooms.
  - List all rooms.
  - Delete rooms (owner-only).
  - AI Rooms: Integrate with Ollama for bot responses based on prompts.
- **Concurrency**: Virtual threads and `ReentrantLock` for thread-safe operations.
- **Persistence**: User credentials and room histories are saved to disk.

---

## Prerequisites

- Java SE 21+
- [Ollama](https://ollama.ai/) (for AI rooms)
- Maven/Gradle (for dependency management)

---

## Setup

### 1. SSL/TLS Configuration
Generate keystore/truststore files:
```bash
# Generate server keystore (auto-fill dummy DN info)
keytool -genkey \
  -alias server \
  -keyalg RSA \
  -keystore server.jks \
  -storepass password \
  -dname "CN=localhost, OU=Unknown, O=Unknown, L=Unknown, ST=Unknown, C=Unknown" \
  -noprompt

# Export server certificate (no prompts needed)
keytool -exportcert \
  -alias server \
  -keystore server.jks \
  -file server.cer \
  -storepass password

# Create client truststore (auto-accept certificate)
keytool -import \
  -alias server \
  -file server.cer \
  -keystore client_truststore.jks \
  -storepass password \
  -noprompt
``` 

### 2. Ollama Setup

1. Install [Ollama](https://ollama.ai/)
2. Start Ollama
```bash
ollama serve
```
3. Download the llama2 model
```bash
ollama pull llama2
```

### 3. Build and Run

1. Install Maven
MacOS/Linux/wcl
```bash
brew install maven
```
2. Server
```bash
mvn clean package
java -jar target/chat-system-1.0-SNAPSHOT-jar-with-dependencies.jar
```
3. Client
```bash
java -cp target/classes client.Client
```

## Usage

### Basic Commands
| Command                   | Format                                 | Example                                 | Output                                   |
|---------------------------|----------------------------------------|-----------------------------------------|-----------------------------------------|
| **Register User**         | `REGISTER <username> <password>`       | `REGISTER alice mySecurePass123`        | `SUCCESS: Registered`                   |
| **Authenticate**          | `AUTH <username> <password>`           | `AUTH alice mySecurePass123`            | `SUCCESS: Authenticated`                |
| **Create Room**           | `CREATE <room_name>`                   | `CREATE library`                        | `ROOM_CREATED`                          |
| **Create AI Room**        | `CREATE_AI_ROOM <room_name> "<prompt>"`| `CREATE_AI_ROOM doodle "Plan a meeting"`| `ROOM_CREATED`                          |
| **Join Room**             | `JOIN <room_name>`                     | `JOIN library`                          | `ROOM_JOINED`                           |
| **Send Message**          | `MSG <room_name> <message>`            | `MSG library Hello everyone!`           | `[library][timestamp] alice: Hello everyone!` |
| **List Rooms**            | `LIST`                                 | `LIST`                                  | `ROOM_LIST library, doodle`             |
| **Leave Room**            | `LEAVE`                                | `LEAVE`                                 | `ROOM_LEFT`                             |
| **Delete Room**           | `DELETE <room_name>`                   | `DELETE library`                        | `ROOM_DELETED`                          |
| **Logout**                | `LOGOUT`                               | `LOGOUT`                                | `SUCCESS: Logged out`                   |
| **Where am I**            | `WHEREAMI`                             | `WHEREAMI`                              | `CURRENT_ROOM library`                  |

---

## Example Workflow

### Step 1: Start the Server
```bash
mvn clean package
java -jar target/chat-system-1.0-SNAPSHOT-jar-with-dependencies.jar
```
Output: 
```
SSL Server started on port 8080
```
### Step 2: Launch a client
```bash 
java -cp target/classes client.Client
```
Output:
```
Connected to server. Type commands to interact.
```
### Step 3: Register and Authenticate
```
REGISTER alice mySecurePass123
AUTH alice mySecurePass123
```
Output:
```
SUCCESS: Registered
SUCCESS: Authenticated
```
### Step 4: Create and Join an AI Room
```
CREATE_AI_ROOM doodle "Summarize key points"
JOIN doodle
```
Output:
```
ROOM_CREATED
ROOM_JOINED
[doodle][25-05-2024 15:00] System: alice joined the room
```
### Step 5: Chat in the AI Room
```
MSG doodle Let's meet at 3 PM tomorrow.
```
Output (to all clients in the room):
```
[doodle][25-05-2024 15:01] alice: Let's meet at 3 PM tomorrow.
[doodle][25-05-2024 15:01] Bot: Meeting scheduled for 3 PM tomorrow. Key points: ...
```
### Step 6: Leave the Room
```
LEAVE
```
Output:
```
ROOM_LEFT
[doodle][25-05-2024 15:02] System: alice left the room
```
### Step 7: Logout
```
LOGOUT
```
Output: 
```
SUCCESS: Logged out
```
## Project Structure

```text
ASSIGN2/
├── doc/                                        # Documentation files
├── room_data/                                  # Persisted room histories
├── src/
│   └── main/
│       └── java/                               # Source code root
│           ├── ai/                             # AI integration (Ollama)
│           ├── client/                         # Client implementation
│           ├── common/                         # Shared protocol and message classes
│           │   ├── Message.java                # Message serialization logic
│           │   └── Protocol.java               # Protocol constants (AUTH, JOIN, etc.)
│           ├── server/                         # Server implementation
│           │   ├── ChatRoom.java               # Room management and broadcast logic
│           │   ├── ClientHandler.java          # Client connection handling
│           │   ├── RoomManager.java            # Room creation/deletion
│           │   ├── Server.java                 # Main server entry point
│           └   └── UserAuthenticator.java      # User registration/authentication
├── target/                                     # Compiled classes (auto-generated)
├── test/                                       # Unit tests (if any)
├── user_data/                                  # Persisted user credentials
│
├── .gitignore                                  # Git exclusion rules
├── client_truststore.jks                       # SSL truststore for clients
├── gson-2.10.1.jar                             # GSON dependency (if not using Maven)
├── pom.xml                                     # Maven build configuration
├── README.md                                   # Project documentation
├── server.cer                                  # Server certificate (exported)
└── server.jks                                  # SSL keystore for the server
```

---

## Notes

### Critical Security Notes
1. **Passwords**:  
   - Replace default passwords (`password`) in `Server.java` and `Client.java` with strong, unique passwords.
   - Never commit sensitive files like `server.jks` or `client_truststore.jks` to version control.

2. **AI Rooms**:  
   - Ensure [Ollama](https://ollama.ai/) is running locally on port `11434`.
   - Install the required model (e.g., `llama2`) before creating AI rooms.

3. **Persistence**:  
   - User credentials are stored in `user_data/users.properties`.
   - Room histories are saved as `.room` files in `room_data/`.

4. **Thread Safety**:  
   - Uses `ReentrantLock` for thread-safe access to shared resources (rooms, user data).

5. **Troubleshooting**:  
   - `SSLHandshakeException`: Regenerate keystore/truststore if passwords mismatch.
   - `AI_ERROR`: Check Ollama logs for model inference failures.

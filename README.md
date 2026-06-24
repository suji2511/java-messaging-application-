# Java Messaging Application

A multi-client chat application built in Java — a multithreaded TCP socket server
that routes broadcast and private messages between multiple concurrent clients,
with both a Swing GUI client and a command-line client.

> 🎓 **University group coursework** (Advanced Programming, University of Greenwich),
> originally developed as a team with [@MadhavPvr2003](https://github.com/MadhavPvr2003).
> This is my maintained copy of the project. Original commit history is preserved.

## Features

- **Multithreaded TCP server** — one handler thread per connected client
- **Broadcast & private messaging** between clients
- **Live member list** that updates as users join and leave
- **Heartbeat monitoring** to detect and drop inactive clients (configurable interval/timeout)
- **Two front-ends:** a Swing desktop GUI and a terminal client
- **Timestamped messages**
- **Design patterns:** Factory (`MessageFactory`) for typed protocol messages; Observer-style broadcast on the server
- **JUnit test suite** covering the server, message factory, and member model

## Tech Stack

Java (Sockets, Multithreading, Swing) · JUnit 4

## Architecture

| Component | Responsibility |
|---|---|
| `ServerLauncher` / `Server` | Accept connections, manage clients, run the heartbeat monitor |
| `ClientHandler` | Per-client thread handling I/O and message routing |
| `MessageFactory` | Build typed protocol messages (broadcast / private / system / members / heartbeat) |
| `ClientGUI` | Swing desktop client |
| `CommandLineClient` | Terminal client |
| `MemberInfo`, `TimestampFormatter` | Supporting utilities |
| `ServerTest`, `MessageFactoryTest`, `MemberTest` | JUnit tests |

## Getting Started

**Prerequisites:** JDK 8+ (JUnit jars for tests are bundled in `lib/`).

```bash
# Compile
javac *.java

# Start the server (default port 12345)
java ServerLauncher
# ...or specify a port:
java ServerLauncher 8080

# In separate terminals, launch one or more clients:
java ClientGUI            # graphical client
java CommandLineClient    # terminal client
```

## Running the Tests

```bash
javac -cp ".:lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar" *.java
java -cp ".:lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar" \
  org.junit.runner.JUnitCore ServerTest MessageFactoryTest MemberTest
```

---

University group project · maintained by [Sujan Devare](https://sujandevare.com)

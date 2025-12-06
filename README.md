# Collaborative Painting App

This is a real-time collaborative painting application for Android. It allows multiple users to connect to a central server and draw on a shared pixel canvas simultaneously. [Server Repository](https://github.com/Cydonia01/CollaborativePaintingAppServer)

## Features

- **Real-time Collaboration:** See changes from other users on your screen instantly.
- **Shared Pixel Canvas:** A grid-based canvas where every user can paint individual pixels.
- **Zoom & Pan:** Pinch to zoom and drag to pan across the canvas to view details or the bigger picture.
- **Client-Server Architecture:** Built on a robust TCP client-server model to ensure reliable message delivery.

## Architecture

The system consists of two main components:

1.  **Android Client:** The Android application built with Kotlin and Jetpack Compose. It provides the user interface, handles touch input, and communicates with the server over TCP.
2.  **Java TCP Server:** A separate Java-based server application that accepts connections from multiple clients, receives paint messages, and broadcasts them to all other connected clients.

## How to Set Up and Run

### Prerequisites

- Android Studio
- Java Development Kit (JDK) for running the server
- An Android device or emulator

### 1. Server Setup

1.  Open the Java server project in your preferred IDE (e.g., IntelliJ, Eclipse).
2.  Run the `Server.java` class to start the server. By default, it will listen on port `5000`.
3.  Note the local IP address of the machine running the server. You can find this by running `ipconfig` on Windows or `ifconfig` / `ip a` on macOS/Linux.

### 2. Client Setup

1.  Clone this repository and open the project in Android Studio.
2.  Navigate to `app/src/main/java/edu/bogazici/collaborative_painting_app/MainActivity.kt`.
3.  Locate the `serverIp` variable and change its value to the IP address of your server machine noted in the previous step.

    ```kotlin
    private val serverIp = "192.168.XX.XX" // <-- Change this to your server's IP
    ```

4.  Run the app on an Android device or emulator. The device must be on the same network as the server.

## How to Use

- **Paint:** Tap on any pixel on the grid to change its color to your selected color.
- **Pan:** Drag one finger across the screen to move the canvas around.
- **Zoom:** Pinch with two fingers to zoom in and out.

## Building the APK

You can build a debug APK to install on devices directly.

1.  In Android Studio, go to **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
2.  Once the build is complete, a notification will appear. Click the **"locate"** link to find the `app-debug.apk` file.
3.  Copy this file to any Android device and install it.

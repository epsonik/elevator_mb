# Elevator System Simulation

This project is a full-stack application that simulates an elevator system in a building, based on the provided recruitment challenge.

## Project Structure

- **`backend/`**: A Spring Boot application that manages the state and logic of the elevator system.
- **`frontend/`**: A React application that provides a user interface to visualize and interact with the elevators.
- **`pom.xml`**: The root Maven `pom.xml` that defines the project as a multi-module build.

## Technologies Used

- **Backend**:
    - Java 17
    - Spring Boot 3
    - Spring WebSocket for real-time communication
    - Maven for dependency management

- **Frontend**:
    - React 18
    - `sockjs-client` and `stompjs` for WebSocket communication

## How to Run

### Backend

1.  Navigate to the `backend` directory:
    ```sh
    cd backend
    ```
2.  Run the Spring Boot application using Maven:
    ```sh
    mvn spring-boot:run
    ```
3.  The backend server will start on `http://localhost:8080`.

### Frontend

1.  Navigate to the `frontend` directory:
    ```sh
    cd frontend
    ```
2.  Install the dependencies:
    ```sh
    npm install
    ```
3.  Start the development server:
    ```sh
    npm start
    ```
4.  Open your browser and go to `http://localhost:3000` to see the application.

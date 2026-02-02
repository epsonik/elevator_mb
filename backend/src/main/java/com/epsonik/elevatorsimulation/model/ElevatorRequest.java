package com.epsonik.elevatorsimulation.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class ElevatorRequest {
    private int fromFloor;
    private int toFloor;
    private Integer elevatorId;
    private Elevator.Direction direction;
    private RequestType type;

    // NOWE POLE: Czas zgłoszenia
    private LocalDateTime requestTime;

    public enum RequestType { PICKUP, DROPOFF }

    public ElevatorRequest(int fromFloor, Elevator.Direction direction) {
        this.fromFloor = fromFloor;
        this.direction = direction;
        this.type = RequestType.PICKUP;
        this.requestTime = LocalDateTime.now(); // Zapisujemy czas utworzenia
    }

    public ElevatorRequest(int elevatorId, int toFloor) {
        this.elevatorId = elevatorId;
        this.toFloor = toFloor;
        this.type = RequestType.DROPOFF;
        this.requestTime = LocalDateTime.now();
    }

    // Konstruktor AllArgsConstructor z Lombok można zostawić lub wygenerować ręcznie jeśli potrzebny
}
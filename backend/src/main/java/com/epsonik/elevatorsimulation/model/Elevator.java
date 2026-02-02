package com.epsonik.elevatorsimulation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Elevator {
    private int id;
    private int currentFloor = 0;
    private Direction direction = Direction.IDLE;
    private ElevatorState state = ElevatorState.IDLE;
    private CopyOnWriteArrayList<Integer> targetFloors = new CopyOnWriteArrayList<>();
    private int doorsTimer = 0;

    // NOWE POLA: Pojemność
    private int maxCapacity = 8; // Domyślnie 8 osób
    private int currentLoad = 0;

    public Elevator(int id) {
        this(id, 8);
    }

    public Elevator(int id, int maxCapacity) {
        this.id = id;
        this.currentFloor = 0;
        this.direction = Direction.IDLE;
        this.state = ElevatorState.IDLE;
        this.targetFloors = new CopyOnWriteArrayList<>();
        this.maxCapacity = maxCapacity;
    }

    public enum Direction {
        UP, DOWN, IDLE
    }

    public enum ElevatorState {
        MOVING, IDLE, DOORS_OPENING, DOORS_CLOSING, FAILURE // Dodano FAILURE
    }
}
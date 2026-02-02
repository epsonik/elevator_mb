package com.epsonik.elevatorsimulation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Building {
    private int numberOfFloors;
    private List<Elevator> elevators;
    private List<Floor> floors;
}

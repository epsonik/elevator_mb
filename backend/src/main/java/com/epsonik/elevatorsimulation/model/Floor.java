package com.epsonik.elevatorsimulation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Floor {
    private int floorNumber;
    private boolean upButtonPressed;
    private boolean downButtonPressed;
}

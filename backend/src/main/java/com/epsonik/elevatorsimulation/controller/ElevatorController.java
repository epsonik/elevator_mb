package com.epsonik.elevatorsimulation.controller;

import com.epsonik.elevatorsimulation.service.ElevatorService;
import com.epsonik.elevatorsimulation.model.Elevator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import java.util.HashMap;
import java.util.Map;

@Controller
public class ElevatorController {

    @Autowired
    private ElevatorService elevatorService;

    @MessageMapping("/status")
    @SendTo("/topic/elevators")
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("elevators", elevatorService.getElevators());
        status.put("floors", elevatorService.getFloors());
        status.put("numberOfFloors", elevatorService.getNumberOfFloors());
        return status;
    }

    @MessageMapping("/requestElevator")
    public void requestElevator(Map<String, Object> request) {
        int floor = (Integer) request.get("floor");
        String directionStr = (String) request.get("direction");
        Elevator.Direction direction = Elevator.Direction.valueOf(directionStr.toUpperCase());
        elevatorService.requestElevator(floor, direction);
    }

    @MessageMapping("/selectFloor")
    public void selectFloor(Map<String, Object> request) {
        int elevatorId = (Integer) request.get("elevatorId");
        int floor = (Integer) request.get("floor");
        elevatorService.selectFloor(elevatorId, floor);
    }

    // NOWE: Symulacja awarii
    @MessageMapping("/toggleFailure")
    public void toggleFailure(Map<String, Object> request) {
        int elevatorId = (Integer) request.get("elevatorId");
        elevatorService.toggleFailure(elevatorId);
    }
}
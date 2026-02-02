package com.epsonik.elevatorsimulation.service;

import com.epsonik.elevatorsimulation.model.Elevator;
import com.epsonik.elevatorsimulation.model.ElevatorRequest;
import com.epsonik.elevatorsimulation.model.Floor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Service
public class ElevatorService {

    private final List<Elevator> elevators = new CopyOnWriteArrayList<>();
    private final List<Floor> floors = new CopyOnWriteArrayList<>();
    private final Queue<ElevatorRequest> pendingRequests = new ConcurrentLinkedQueue<>();
    private final SimpMessagingTemplate messagingTemplate;

    private final int numberOfFloors;
    private final int numberOfElevators;
    private final int doorTimeSeconds;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public ElevatorService(
            SimpMessagingTemplate messagingTemplate,
            @Value("${elevator.floors:10}") int numberOfFloors,
            @Value("${elevator.elevators:3}") int numberOfElevators,
            @Value("${elevator.door-time:3}") int doorTimeSeconds) {

        this.messagingTemplate = messagingTemplate;
        this.numberOfFloors = numberOfFloors;
        this.numberOfElevators = numberOfElevators;
        this.doorTimeSeconds = doorTimeSeconds;

        for (int i = 1; i <= numberOfElevators; i++) {
            elevators.add(new Elevator(i, 8)); // Ustawiamy pojemność na 8
        }
        for (int i = 0; i < numberOfFloors; i++) {
            floors.add(new Floor(i, false, false));
        }
    }

    @PostConstruct
    public void startSimulation() {
        scheduler.scheduleAtFixedRate(this::updateElevators, 0, 500, TimeUnit.MILLISECONDS);
    }

    // ... Gettery bez zmian ...
    public List<Elevator> getElevators() { return Collections.unmodifiableList(elevators); }
    public List<Floor> getFloors() { return Collections.unmodifiableList(floors); }
    public int getNumberOfFloors() { return numberOfFloors; }

    public void requestElevator(int fromFloor, Elevator.Direction direction) {
        if (fromFloor < 0 || fromFloor >= numberOfFloors) throw new IllegalArgumentException("Invalid floor");

        ElevatorRequest request = new ElevatorRequest(fromFloor, direction);
        pendingRequests.add(request);

        Floor floor = floors.get(fromFloor);
        if (direction == Elevator.Direction.UP) floor.setUpButtonPressed(true);
        else if (direction == Elevator.Direction.DOWN) floor.setDownButtonPressed(true);

        broadcastUpdate();
    }

    public void selectFloor(int elevatorId, int targetFloor) {
        if (targetFloor < 0 || targetFloor >= numberOfFloors) throw new IllegalArgumentException("Invalid floor");

        Elevator elevator = elevators.stream()
                .filter(e -> e.getId() == elevatorId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid elevator ID"));

        // AWARIA: Nie przyjmujemy poleceń, jeśli winda jest zepsuta
        if (elevator.getState() == Elevator.ElevatorState.FAILURE) return;

        synchronized (elevator) {
            if (!elevator.getTargetFloors().contains(targetFloor)) {
                elevator.getTargetFloors().add(targetFloor);
                sortTargetFloors(elevator);
            }
        }
        broadcastUpdate();
    }

    // Nowe metody do sterowania Awarią
    public void toggleFailure(int elevatorId) {
        elevators.stream().filter(e -> e.getId() == elevatorId).findFirst().ifPresent(elevator -> {
            if (elevator.getState() == Elevator.ElevatorState.FAILURE) {
                elevator.setState(Elevator.ElevatorState.IDLE); // Naprawa
            } else {
                elevator.setState(Elevator.ElevatorState.FAILURE); // Awaria
                elevator.getTargetFloors().clear(); // Czyścimy kolejkę przy awarii
            }
            broadcastUpdate();
        });
    }

    private void updateElevators() {
        for (Elevator elevator : elevators) {
            // AWARIA: Jeśli winda zepsuta, pomijamy logikę ruchu
            if (elevator.getState() == Elevator.ElevatorState.FAILURE) continue;

            synchronized (elevator) {
                moveElevator(elevator);
            }
        }

        Iterator<ElevatorRequest> iterator = pendingRequests.iterator();
        while (iterator.hasNext()) {
            ElevatorRequest request = iterator.next();
            if (assignRequestToElevator(request)) {
                iterator.remove();
            }
        }
        broadcastUpdate();
    }

    private void moveElevator(Elevator elevator) {
        if (elevator.getDoorsTimer() > 0) {
            elevator.setDoorsTimer(elevator.getDoorsTimer() - 1);
            if (elevator.getDoorsTimer() == 0) {
                elevator.setState(Elevator.ElevatorState.DOORS_CLOSING);
            }
            return;
        }

        if (elevator.getTargetFloors().isEmpty()) {
            elevator.setState(Elevator.ElevatorState.IDLE);
            elevator.setDirection(Elevator.Direction.IDLE);
            return;
        }

        int nextTarget = elevator.getTargetFloors().get(0);

        if (elevator.getCurrentFloor() == nextTarget) {
            elevator.getTargetFloors().remove(0);
            elevator.setState(Elevator.ElevatorState.DOORS_OPENING);
            elevator.setDoorsTimer(doorTimeSeconds * 2);

            // LOGIKA POJEMNOŚCI: Symulacja wymiany pasażerów
            // Przyjmujemy uproszczenie: jeśli winda się zatrzymuje, ktoś wysiada (-1)
            // Jeśli zatrzymała się z powodu wezwania (nie wyboru wewnątrz), ktoś wsiada (+1)

            // 1. Ktoś wysiada (zawsze zwalniamy miejsce przy zatrzymaniu, jeśli load > 0)
            if (elevator.getCurrentLoad() > 0) {
                elevator.setCurrentLoad(elevator.getCurrentLoad() - 1);
            }

            // 2. Obsługa przycisków na piętrze (ktoś wsiada)
            Floor floor = floors.get(elevator.getCurrentFloor());
            boolean pickedUp = false;

            if (elevator.getDirection() == Elevator.Direction.UP && floor.isUpButtonPressed()) {
                floor.setUpButtonPressed(false);
                pickedUp = true;
            } else if (elevator.getDirection() == Elevator.Direction.DOWN && floor.isDownButtonPressed()) {
                floor.setDownButtonPressed(false);
                pickedUp = true;
            } else if (elevator.getDirection() == Elevator.Direction.IDLE && (floor.isUpButtonPressed() || floor.isDownButtonPressed())) {
                // Przypadek, gdy winda przyjechała do wezwania jako IDLE
                floor.setUpButtonPressed(false);
                floor.setDownButtonPressed(false);
                pickedUp = true;
            }

            // Zwiększamy obciążenie tylko jeśli ktoś wsiadł (request z korytarza)
            if (pickedUp && elevator.getCurrentLoad() < elevator.getMaxCapacity()) {
                elevator.setCurrentLoad(elevator.getCurrentLoad() + 1);
            }

        } else {
            elevator.setState(Elevator.ElevatorState.MOVING);
            if (elevator.getCurrentFloor() < nextTarget) {
                elevator.setDirection(Elevator.Direction.UP);
                elevator.setCurrentFloor(elevator.getCurrentFloor() + 1);
            } else {
                elevator.setDirection(Elevator.Direction.DOWN);
                elevator.setCurrentFloor(elevator.getCurrentFloor() - 1);
            }
            checkIntermediateStop(elevator);
        }
    }

    private void checkIntermediateStop(Elevator elevator) {
        // POJEMNOŚĆ: Jeśli winda jest pełna, nie zatrzymuj się po nowych pasażerów!
        if (elevator.getCurrentLoad() >= elevator.getMaxCapacity()) {
            return;
        }

        int currentFloor = elevator.getCurrentFloor();
        Floor floor = floors.get(currentFloor);
        boolean shouldStop = false;

        if (elevator.getDirection() == Elevator.Direction.UP && floor.isUpButtonPressed()) {
            shouldStop = true;
        } else if (elevator.getDirection() == Elevator.Direction.DOWN && floor.isDownButtonPressed()) {
            shouldStop = true;
        }

        if (shouldStop) {
            if (!elevator.getTargetFloors().contains(currentFloor)) {
                elevator.getTargetFloors().add(0, currentFloor);
            }
            // Usuwamy request z pending, bo właśnie go obsługujemy "w locie"
            pendingRequests.removeIf(r -> r.getFromFloor() == currentFloor && r.getDirection() == elevator.getDirection());
        }
    }

    private boolean assignRequestToElevator(ElevatorRequest request) {
        // AGING: Przekazujemy request zamiast samych parametrów, aby mieć dostęp do timestamp
        Elevator bestElevator = findBestElevator(request);

        if (bestElevator != null) {
            synchronized (bestElevator) {
                if (!bestElevator.getTargetFloors().contains(request.getFromFloor())) {
                    bestElevator.getTargetFloors().add(request.getFromFloor());
                    sortTargetFloors(bestElevator);
                }
            }
            return true;
        }
        return false;
    }

    private Elevator findBestElevator(ElevatorRequest request) {
        Elevator bestElevator = null;
        int bestScore = Integer.MAX_VALUE;

        // AGING: Obliczamy czas oczekiwania w sekundach
        long waitingSeconds = Duration.between(request.getRequestTime(), LocalDateTime.now()).getSeconds();
        boolean isStarving = waitingSeconds > 20; // Próg głodzenia: 20 sekund

        for (Elevator elevator : elevators) {
            // AWARIA: Pomijamy zepsute windy
            if (elevator.getState() == Elevator.ElevatorState.FAILURE) continue;

            // POJEMNOŚĆ: Pomijamy windy pełne (chyba że jadą na to piętro zeby kogoś wysadzić, ale to logika dispatchera)
            // Jeśli winda jest pełna i w ruchu, nie może przyjąć nowego PICKUP
            if (elevator.getCurrentLoad() >= elevator.getMaxCapacity()) continue;

            int score = calculateElevatorScore(elevator, request.getFromFloor(), request.getDirection());

            // AGING: Jeśli pasażer czeka długo, drastycznie obniżamy koszt (zwiększamy priorytet)
            // dla każdej windy, która może go obsłużyć.
            if (isStarving) {
                score -= 1000;
            }

            if (score < bestScore) {
                bestScore = score;
                bestElevator = elevator;
            }
        }
        return bestElevator;
    }

    private int calculateElevatorScore(Elevator elevator, int targetFloor, Elevator.Direction requestDirection) {
        int distance = Math.abs(elevator.getCurrentFloor() - targetFloor);

        if (elevator.getState() == Elevator.ElevatorState.IDLE) {
            return distance;
        }

        if (elevator.getDirection() == requestDirection) {
            if (requestDirection == Elevator.Direction.UP && elevator.getCurrentFloor() <= targetFloor) {
                return distance;
            } else if (requestDirection == Elevator.Direction.DOWN && elevator.getCurrentFloor() >= targetFloor) {
                return distance;
            }
        }
        return distance + numberOfFloors + 5;
    }

    private void sortTargetFloors(Elevator elevator) {
        List<Integer> targets = new ArrayList<>(elevator.getTargetFloors());
        int currentFloor = elevator.getCurrentFloor();
        if (targets.isEmpty()) return;

        List<Integer> floorsAbove = targets.stream().filter(f -> f > currentFloor).sorted().collect(Collectors.toList());
        List<Integer> floorsBelow = targets.stream().filter(f -> f < currentFloor).sorted(Comparator.reverseOrder()).collect(Collectors.toList());
        List<Integer> floorsAtCurrent = targets.stream().filter(f -> f == currentFloor).collect(Collectors.toList());

        elevator.getTargetFloors().clear();

        if (elevator.getDirection() == Elevator.Direction.UP || (elevator.getDirection() == Elevator.Direction.IDLE && !floorsAbove.isEmpty())) {
            elevator.getTargetFloors().addAll(floorsAtCurrent);
            elevator.getTargetFloors().addAll(floorsAbove);
            elevator.getTargetFloors().addAll(floorsBelow);
        } else {
            elevator.getTargetFloors().addAll(floorsAtCurrent);
            elevator.getTargetFloors().addAll(floorsBelow);
            elevator.getTargetFloors().addAll(floorsAbove);
        }
    }

    private void broadcastUpdate() {
        Map<String, Object> update = new HashMap<>();
        update.put("elevators", elevators);
        update.put("floors", floors);
        update.put("numberOfFloors", numberOfFloors);
        messagingTemplate.convertAndSend("/topic/elevators", update);
    }
}
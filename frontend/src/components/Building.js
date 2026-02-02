import React from 'react';
import Floor from './Floor';
import './Building.css';

const Building = ({ floors, numberOfFloors, elevators, onCallElevator }) => {
  // Sort floors in descending order (top to bottom)
  const sortedFloors = [...floors].sort((a, b) => b.floorNumber - a.floorNumber);

  return (
    <div className="building">
      <div className="building-header">
        <h2>Building ({numberOfFloors} Floors)</h2>
      </div>
      
      <div className="building-visualization">
        <div className="floors-container">
          {sortedFloors.map((floor) => (
            <Floor
              key={floor.floorNumber}
              floor={floor}
              numberOfFloors={numberOfFloors}
              onCallElevator={onCallElevator}
            />
          ))}
        </div>
        
        <div className="elevators-shaft">
          {elevators.map((elevator) => {
            // Calculate position based on current floor
            const totalHeight = numberOfFloors * 60; // 60px per floor
            const position = (elevator.currentFloor * 60) + 30; // lub inna wartość centrująca

            return (
              <div
                key={elevator.id}
                className={`elevator-car ${elevator.state.toLowerCase()}`}
                style={{
                  bottom: `${position}px`,
                  left: `${(elevator.id - 1) * 80}px`
                }}
              >
                <div className="elevator-car-content">
                  <div className="elevator-car-id">{elevator.id}</div>
                  <div className="elevator-car-direction">
                    {elevator.direction === 'UP' ? '↑' : elevator.direction === 'DOWN' ? '↓' : '•'}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};

export default Building;

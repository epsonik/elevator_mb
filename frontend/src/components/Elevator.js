import React from 'react';
import './Elevator.css';

const Elevator = ({ elevator, numberOfFloors, onSelectFloor }) => {
  const handleFloorClick = (floor) => {
    if (floor !== elevator.currentFloor) {
      onSelectFloor(elevator.id, floor);
    }
  };

  const getDirectionIcon = () => {
    if (elevator.direction === 'UP') return '↑';
    if (elevator.direction === 'DOWN') return '↓';
    return '•';
  };

  return (
    <div className="elevator">
      <div className="elevator-header">
        <h3>Elevator {elevator.id}</h3>
        <span className={`direction ${elevator.direction.toLowerCase()}`}>
          {getDirectionIcon()}
        </span>
      </div>
      
      <div className="elevator-info">
        <div className="current-floor">
          Floor: <strong>{elevator.currentFloor}</strong>
        </div>
        <div className="state">
          Status: <span className={`status ${elevator.state.toLowerCase()}`}>
            {elevator.state.replace(/_/g, ' ')}
          </span>
        </div>
        {elevator.targetFloors.length > 0 && (
          <div className="targets">
            Queue: {elevator.targetFloors.join(', ')}
          </div>
        )}
      </div>

      <div className="floor-selector">
        <div className="floor-buttons">
          {[...Array(numberOfFloors)].map((_, i) => {
            const floor = numberOfFloors - 1 - i;
            const isCurrentFloor = floor === elevator.currentFloor;
            const isTarget = elevator.targetFloors.includes(floor);
            
            return (
              <button
                key={floor}
                className={`floor-button ${isCurrentFloor ? 'current' : ''} ${isTarget ? 'target' : ''}`}
                onClick={() => handleFloorClick(floor)}
                disabled={isCurrentFloor}
              >
                {floor}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};

export default Elevator;

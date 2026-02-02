import React from 'react';
import './Floor.css';

const Floor = ({ floor, numberOfFloors, onCallElevator }) => {
  const isTopFloor = floor.floorNumber === numberOfFloors - 1;
  const isGroundFloor = floor.floorNumber === 0;

  return (
    <div className="floor">
      <div className="floor-number">
        <strong>Floor {floor.floorNumber}</strong>
      </div>
      
      <div className="call-buttons">
        {!isTopFloor && (
          <button
            className={`call-button up ${floor.upButtonPressed ? 'pressed' : ''}`}
            onClick={() => onCallElevator(floor.floorNumber, 'UP')}
            disabled={floor.upButtonPressed}
          >
            ↑ Up
          </button>
        )}
        
        {!isGroundFloor && (
          <button
            className={`call-button down ${floor.downButtonPressed ? 'pressed' : ''}`}
            onClick={() => onCallElevator(floor.floorNumber, 'DOWN')}
            disabled={floor.downButtonPressed}
          >
            ↓ Down
          </button>
        )}
      </div>
    </div>
  );
};

export default Floor;

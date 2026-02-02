import React, { useState, useEffect } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import Building from './components/Building';
import Elevator from './components/Elevator';
import './App.css';

function App() {
  const [elevators, setElevators] = useState([]);
  const [floors, setFloors] = useState([]);
  const [numberOfFloors, setNumberOfFloors] = useState(10);
  const [client, setClient] = useState(null);
  const [connected, setConnected] = useState(false);

  useEffect(() => {
    const stompClient = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
      onConnect: () => {
        console.log('Connected to WebSocket');
        setConnected(true);
        
        stompClient.subscribe('/topic/elevators', message => {
          const data = JSON.parse(message.body);
          setElevators(data.elevators || []);
          setFloors(data.floors || []);
          setNumberOfFloors(data.numberOfFloors || 10);
        });

        // Request initial status
        stompClient.publish({ destination: '/app/status' });
      },
      onStompError: (frame) => {
        console.error('Broker reported error: ' + frame.headers['message']);
        console.error('Additional details: ' + frame.body);
        setConnected(false);
      },
      onDisconnect: () => {
        console.log('Disconnected from WebSocket');
        setConnected(false);
      }
    });

    stompClient.activate();
    setClient(stompClient);

    return () => {
      stompClient.deactivate();
    };
  }, []);

  const handleCallElevator = (floor, direction) => {
    if (client && connected) {
      client.publish({
        destination: '/app/requestElevator',
        body: JSON.stringify({ floor, direction })
      });
    }
  };

  const handleSelectFloor = (elevatorId, floor) => {
    if (client && connected) {
      client.publish({
        destination: '/app/selectFloor',
        body: JSON.stringify({ elevatorId, floor })
      });
    }
  };

  return (
    <div className="App">
      <header className="App-header">
        <h1>Elevator Simulation</h1>
        <div className="connection-status">
          {connected ? (
            <span className="status-connected">● Connected</span>
          ) : (
            <span className="status-disconnected">● Disconnected</span>
          )}
        </div>
      </header>
      
      <main className="main-content">
        <div className="simulation-container">
          <div className="building-section">
            <Building
              floors={floors}
              numberOfFloors={numberOfFloors}
              elevators={elevators}
              onCallElevator={handleCallElevator}
            />
          </div>
          
          <div className="elevators-section">
            <h2>Elevator Controls</h2>
            <div className="elevators-grid">
              {elevators.map(elevator => (
                <Elevator
                  key={elevator.id}
                  elevator={elevator}
                  numberOfFloors={numberOfFloors}
                  onSelectFloor={handleSelectFloor}
                />
              ))}
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}

export default App;

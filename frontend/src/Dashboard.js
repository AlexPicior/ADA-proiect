import React, { useEffect, useState } from 'react';
import axios from 'axios';
import MapView from './MapView';

function Dashboard() {
  const [spots, setSpots] = useState([]);
  useEffect(() => {
    axios.get('/api/parking-spots').then(res => setSpots(res.data));
  }, []);
  return (
    <div>
      <h2>Dashboard</h2>
      <MapView />
      <h3>Parking Spots</h3>
      <ul>
        {spots.map(spot => (
          <li key={spot.id}>{spot.spotId} [{spot.zone}] - {spot.hourlyRate} RON/h</li>
        ))}
      </ul>
    </div>
  );
}

export default Dashboard;

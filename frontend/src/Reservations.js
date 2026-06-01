import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { apiBaseUrl } from './config';

function Reservations() {
  const [reservations, setReservations] = useState([]);
  const [message, setMessage] = useState('');

  useEffect(() => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) return;
    const user = JSON.parse(saved);

    (async () => {
      try {
        const res = await axios.get(`${apiBaseUrl}/api/reservations`, {
          params: { userId: user.id }
        });
        setReservations(res.data);
      } catch (err) {
        setMessage('Unable to load reservations.');
      }
    })();
  }, []);

  return (
    <div className="card">
      <h3>Your Reservations</h3>
      {message && <div className="alert-message">{message}</div>}
      {reservations.length === 0 ? (
        <p className="empty-state">No reservations yet.</p>
      ) : (
        <ul className="reservation-list">
          {reservations.map(r => (
            <li key={r.id} className="spot-item">
              <div>
                <strong>{r.parkingSpot?.spotId || r.parkingSpotId}</strong>
                <div className="spot-meta">{new Date(r.startTime).toLocaleString()} — {new Date(r.endTime).toLocaleString()}</div>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export default Reservations;

import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import MapView from './MapView';
import { apiBaseUrl } from './config';

function Dashboard() {
  const navigate = useNavigate();
  const [spots, setSpots] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [recommendation, setRecommendation] = useState(null);
  const [user, setUser] = useState(null);
  const [message, setMessage] = useState('');
  const baseUrl = apiBaseUrl;

  useEffect(() => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) {
      navigate('/');
      return;
    }
    const currentUser = JSON.parse(saved);
    setUser(currentUser);
  }, [navigate]);

  useEffect(() => {
    if (!user) return;

    const loadData = async () => {
      try {
        const [spotsRes, notificationsRes] = await Promise.all([
          axios.get(`${baseUrl}/api/parking-spots`),
          axios.get(`${baseUrl}/api/notifications/user/${user.id}`)
        ]);
        setSpots(spotsRes.data);
        setNotifications(notificationsRes.data);
      } catch (err) {
        const detail = err.response?.data?.message || err.message || 'Unable to load dashboard data.';
        setMessage(`Unable to load dashboard data. ${detail}`);
      }
    };

    loadData();
  }, [user, baseUrl]);

  const handleLogout = () => {
    localStorage.removeItem('parkingUser');
    navigate('/');
  };

  const handleReserve = async (spot) => {
    if (!user) return;
    setMessage('');
    try {
      const now = new Date();
      const end = new Date(now.getTime() + 60 * 60 * 1000);
      await axios.post(`${baseUrl}/api/reservations`, {
        userId: user.id,
        parkingSpotId: spot.id,
        startTime: now.toISOString(),
        endTime: end.toISOString()
      });
      setMessage(`Reservation created for ${spot.spotId}.`);
    } catch (err) {
      setMessage('Failed to create reservation.');
    }
  };

  const askRecommendation = () => {
    if (!navigator.geolocation) {
      setMessage('Geolocation is unavailable in this browser.');
      return;
    }
    navigator.geolocation.getCurrentPosition(async (position) => {
      try {
        const zone = spots[0]?.zone || 'default';
        const res = await axios.get(`${baseUrl}/api/ai/recommend`, {
          params: {
            zone,
            lat: position.coords.latitude,
            lng: position.coords.longitude
          }
        });
        setRecommendation(res.data);
      } catch (err) {
        setMessage('Unable to get AI recommendation.');
      }
    }, () => {
      setMessage('Location permission required to get recommendations.');
    });
  };

  return (
    <div className="dashboard-page">
      <header className="dashboard-header">
        <div>
          <h2 className="dashboard-title">Dashboard</h2>
          {user && <p className="dashboard-subtitle">Welcome, {user.username || user.email || 'Guest'}</p>}
        </div>
        <button className="secondary-button" onClick={handleLogout}>Logout</button>
      </header>

      {message && <div className="alert-message">{message}</div>}

      <section className="card">
        <div className="section-heading">
          <div>
            <h3>Parking Map</h3>
            <p className="section-subtitle">Visualize parking spots and recommendations.</p>
          </div>
        </div>
        <MapView spots={spots} recommendation={recommendation} />
      </section>

      <section className="card">
        <div className="section-heading">
          <div>
            <h3>Parking Spots</h3>
            <p className="section-subtitle">Reserve a spot with a single click.</p>
          </div>
          <button className="primary-button" onClick={askRecommendation}>Get AI Recommendation</button>
        </div>
        <ul className="spot-list">
          {spots.map(spot => (
            <li key={spot.id} className="spot-item">
              <div>
                <strong>{spot.spotId}</strong>
                <span className="spot-zone">{spot.zone}</span>
                <div className="spot-meta">{spot.hourlyRate} RON/h</div>
              </div>
              <button className="secondary-button" onClick={() => handleReserve(spot)}>Reserve</button>
            </li>
          ))}
        </ul>
      </section>

      {recommendation && (
        <section className="card recommendation-card">
          <h3>AI Recommendation</h3>
          <div className="recommendation-content">
            <p><strong>Spot:</strong> {recommendation.recommendedSpotId}</p>
            <p><strong>Confidence:</strong> {recommendation.confidence}</p>
            <p><strong>Zone:</strong> {recommendation.zone}</p>
          </div>
        </section>
      )}

      <section className="card notifications-card">
        <h3>Notifications</h3>
        {notifications.length === 0 ? (
          <p className="empty-state">No notifications yet.</p>
        ) : (
          <ul className="notification-list">
            {notifications.map(note => (
              <li key={note.id} className="notification-item">
                <span>{note.message}</span>
                <small>{new Date(note.timestamp).toLocaleString()}</small>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}

export default Dashboard;

import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import MapView from './MapView';
import { apiBaseUrl } from './config';
import { fallbackSpots } from './spotData';

function Dashboard() {
  const navigate = useNavigate();
  const [spots, setSpots] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [recommendation, setRecommendation] = useState(null);
  const [user, setUser] = useState(null);
  const [message, setMessage] = useState('');
  const [reservationDialogOpen, setReservationDialogOpen] = useState(false);
  const [reservationSpot, setReservationSpot] = useState(null);
  const [reservationData, setReservationData] = useState({
    name: '',
    email: '',
    startTime: '',
    endTime: '',
    paymentMethod: 'card',
    cardNumber: ''
  });
  const [reservationError, setReservationError] = useState('');
  const baseUrl = apiBaseUrl;

  const augmentSpots = (rawSpots) => {
    const spotsToUse = rawSpots.length > 0 ? rawSpots : fallbackSpots;
    return spotsToUse.map(spot => {
      const totalCount = Math.max(4, Math.floor(Math.random() * 6) + 4);
      const availableCount = Math.floor(Math.random() * (totalCount + 1));
      return {
        ...spot,
        totalCount,
        availableCount,
        status: availableCount > 0 ? 'Available' : 'Full'
      };
    });
  };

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
        const loadedSpots = spotsRes.data || [];
        setSpots(augmentSpots(loadedSpots));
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

  const openReservationForm = (spot) => {
    if (!user) return;
    const now = new Date();
    const later = new Date(now.getTime() + 60 * 60 * 1000);
    setReservationSpot(spot);
    setReservationError('');
    setReservationData({
      name: user.username || user.displayName || '',
      email: user.email || '',
      startTime: now.toISOString().slice(0, 16),
      endTime: later.toISOString().slice(0, 16),
      paymentMethod: 'card',
      cardNumber: ''
    });
    setReservationDialogOpen(true);
  };

  const closeReservationForm = () => {
    setReservationDialogOpen(false);
    setReservationSpot(null);
    setReservationError('');
  };

  const handleReservationChange = (event) => {
    const { name, value } = event.target;
    setReservationData(prev => ({ ...prev, [name]: value }));
  };

  const handleReservationSubmit = async (event) => {
    event.preventDefault();
    if (!reservationSpot || !user) return;
    setReservationError('');

    const start = new Date(reservationData.startTime);
    const end = new Date(reservationData.endTime);
    if (isNaN(start.getTime()) || isNaN(end.getTime())) {
      setReservationError('Please select valid start and end times.');
      return;
    }
    if (start >= end) {
      setReservationError('End time must be after start time.');
      return;
    }
    if (reservationData.paymentMethod === 'card' && reservationData.cardNumber.trim().length < 12) {
      setReservationError('Enter a valid card number.');
      return;
    }

    try {
      await axios.post(`${baseUrl}/api/reservations`, {
        userId: user.id,
        parkingSpotId: reservationSpot.id,
        startTime: start.toISOString(),
        endTime: end.toISOString()
      });
      setMessage(`Reservation created for ${reservationSpot.spotId}.`);
      setSpots(prev => prev.map(s => s.id === reservationSpot.id ? {
        ...s,
        availableCount: Math.max(0, s.availableCount - 1),
        status: Math.max(0, s.availableCount - 1) > 0 ? 'Available' : 'Full'
      } : s));
      closeReservationForm();
      navigate('/reservations');
    } catch (err) {
      setReservationError('Failed to create reservation. Please try again.');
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
        <MapView spots={spots} recommendation={recommendation} onReserve={openReservationForm} />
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
                {spot.location && <div className="spot-location">{spot.location}</div>}
                <div className="spot-meta">{spot.hourlyRate} RON/h</div>
                <div className={`spot-availability ${spot.status === 'Full' ? 'spot-full' : 'spot-available'}`}>
                  {spot.status} — {spot.availableCount}/{spot.totalCount} free
                </div>
              </div>
              <button
                className="secondary-button"
                onClick={() => openReservationForm(spot)}
                disabled={spot.availableCount === 0}
              >
                {spot.availableCount === 0 ? 'Full' : 'Reserve'}
              </button>
            </li>
          ))}
        </ul>
      </section>

      {reservationDialogOpen && reservationSpot && (
        <div className="modal-overlay" onClick={closeReservationForm}>
          <div className="modal-card" onClick={e => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Reserve {reservationSpot.spotId}</h3>
              <button className="modal-close" onClick={closeReservationForm}>×</button>
            </div>
            <form className="reservation-form" onSubmit={handleReservationSubmit}>
              <label className="form-label">
                Name
                <input
                  className="text-input"
                  name="name"
                  value={reservationData.name}
                  onChange={handleReservationChange}
                  placeholder="Your name"
                  required
                />
              </label>
              <label className="form-label">
                Email
                <input
                  className="text-input"
                  name="email"
                  value={reservationData.email}
                  onChange={handleReservationChange}
                  placeholder="Your email"
                  required
                />
              </label>
              <div className="reservation-row">
                <label className="form-label">
                  Start
                  <input
                    className="text-input"
                    type="datetime-local"
                    name="startTime"
                    value={reservationData.startTime}
                    onChange={handleReservationChange}
                    required
                  />
                </label>
                <label className="form-label">
                  End
                  <input
                    className="text-input"
                    type="datetime-local"
                    name="endTime"
                    value={reservationData.endTime}
                    onChange={handleReservationChange}
                    required
                  />
                </label>
              </div>
              <label className="form-label">
                Payment method
                <select
                  className="text-input"
                  name="paymentMethod"
                  value={reservationData.paymentMethod}
                  onChange={handleReservationChange}
                >
                  <option value="card">Credit card</option>
                  <option value="paypal">PayPal</option>
                </select>
              </label>
              {reservationData.paymentMethod === 'card' && (
                <label className="form-label">
                  Card number
                  <input
                    className="text-input"
                    name="cardNumber"
                    value={reservationData.cardNumber}
                    onChange={handleReservationChange}
                    placeholder="1234 5678 9012 3456"
                    required
                  />
                </label>
              )}
              <div className="reservation-summary">
                <span>Estimated cost:</span>
                <strong>{reservationSpot.hourlyRate.toFixed(2)} RON/h</strong>
              </div>
              {reservationError && <div className="alert-message">{reservationError}</div>}
              <div className="reservation-actions">
                <button type="button" className="secondary-button" onClick={closeReservationForm}>Cancel</button>
                <button type="submit" className="primary-button">Confirm reservation</button>
              </div>
            </form>
          </div>
        </div>
      )}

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

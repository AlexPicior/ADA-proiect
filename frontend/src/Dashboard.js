import React, { useCallback, useContext, useEffect, useState } from 'react';
import apiClient from './apiClient';
import { useNavigate } from 'react-router-dom';
import MapView from './MapView';
import { getApiBaseUrl } from './config';
import { RegionContext } from './RegionContext';
import { fallbackSpots } from './spotData';

function Dashboard() {
  const navigate = useNavigate();
  const [spots, setSpots] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [watchedSpotIds, setWatchedSpotIds] = useState(new Set());
  const [watchLoadingSpotId, setWatchLoadingSpotId] = useState(null);
  const [recommendation, setRecommendation] = useState(null);
  const [nearbySpot, setNearbySpot] = useState(null);
  const [userLocation, setUserLocation] = useState(null);
  const [searchLoading, setSearchLoading] = useState(false);
  const [user, setUser] = useState(null);
  const [message, setMessage] = useState('');
  const [reservationDialogOpen, setReservationDialogOpen] = useState(false);
  const [reservationSpot, setReservationSpot] = useState(null);
  const { region } = useContext(RegionContext);
  const [reservationData, setReservationData] = useState({
    name: '',
    email: '',
    startTime: '',
    endTime: '',
    paymentMethod: 'card',
    cardNumber: ''
  });
  const [reservationError, setReservationError] = useState('');

  const shouldRefreshDashboard = (reason) => {
    const allowedReasons = new Set([
      'reservation-created',
      'reservation-canceled',
      'parking-updated',
      'parking-spot-created',
      'parking-spot-updated',
      'parking-spot-deleted',
      'notification-created',
      'notification-deleted',
      'watch-created',
      'watch-updated',
      'watched-spot-available'
    ]);
    return allowedReasons.has(reason);
  };

  const normalizeSpot = (spot) => {
    const totalCount = spot.capacity || spot.totalCount || 8;
    const availableCount = typeof spot.availableCount === 'number'
      ? spot.availableCount
      : totalCount;

    return {
      ...spot,
      totalCount,
      availableCount,
      status: availableCount > 0 ? 'Available' : 'Full'
    };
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

  const loadData = useCallback(async () => {
    if (!user) return;

    try {
      const baseUrl = getApiBaseUrl(region);
      const [spotsRes, notificationsRes, watchesRes] = await Promise.all([
        apiClient.get(`${baseUrl}/api/parking-spots`),
        apiClient.get(`${baseUrl}/api/notifications/user/${user.id}`),
        apiClient.get(`${baseUrl}/api/notifications/watch/user/${user.id}`)
      ]);

      const loadedSpots = (spotsRes.data || []).map(normalizeSpot);
      setSpots(loadedSpots.length ? loadedSpots : fallbackSpots.map(normalizeSpot));
      setNotifications(notificationsRes.data || []);
      const watchedIds = (watchesRes.data || []).map(watch => watch.parkingSpotId);
      setWatchedSpotIds(new Set(watchedIds));
    } catch (err) {
      const detail = err.response?.data?.message || err.message || 'Unable to load dashboard data.';
      setMessage(`Unable to load dashboard data. ${detail}`);
    }
  }, [user, region]);

  useEffect(() => {
    if (!user) return;
    loadData();
    const interval = setInterval(loadData, 60000);
    return () => clearInterval(interval);
  }, [user, region]);

  useEffect(() => {
    if (!user) return;

    const baseUrl = getApiBaseUrl(region);
    const streamUrl = `${baseUrl}/api/stream?userId=${user.id}${user.token ? `&token=${encodeURIComponent(user.token)}` : ''}`;
    const stream = new EventSource(streamUrl);
    const refreshHandler = (event) => {
      try {
        const payload = JSON.parse(event.data);
        if (shouldRefreshDashboard(payload.reason)) {
          loadData();
        }
      } catch {
        loadData();
      }
    };

    stream.addEventListener('refresh', refreshHandler);
    stream.onerror = () => {
      // Keep fallback polling active if stream reconnects slowly.
    };

    return () => {
      stream.removeEventListener('refresh', refreshHandler);
      stream.close();
    };
  }, [user, region, loadData]);

  const handleLogout = () => {
    localStorage.removeItem('parkingUser');
    localStorage.removeItem('parkingRegion');
    navigate('/');
  };

  const handleWatchSpot = async (spot) => {
    if (!user || !spot?.id) return;
    if (watchedSpotIds.has(spot.id)) return;

    setWatchLoadingSpotId(spot.id);
    try {
      const baseUrl = getApiBaseUrl(region);
      await apiClient.post(`${baseUrl}/api/notifications/watch`, {
        userId: user.id,
        parkingSpotId: spot.id
      });
      setWatchedSpotIds(prev => {
        const next = new Set(prev);
        next.add(spot.id);
        return next;
      });
      setMessage(`We will notify you when ${spot.spotId} has available parking.`);
    } catch (err) {
      const status = err.response?.status;
      if (status === 409) {
        setWatchedSpotIds(prev => {
          const next = new Set(prev);
          next.add(spot.id);
          return next;
        });
        setMessage(`You are already watching ${spot.spotId}.`);
      } else {
        const detail = err.response?.data?.message || 'Unable to enable notification for this spot.';
        setMessage(detail);
      }
    } finally {
      setWatchLoadingSpotId(null);
    }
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
      const baseUrl = getApiBaseUrl(region);
      await apiClient.post(`${baseUrl}/api/reservations`, {
        userId: user.id,
        parkingSpotId: reservationSpot.id,
        startTime: start.toISOString(),
        endTime: end.toISOString()
      });
      setMessage(`Reservation created for ${reservationSpot.spotId}.`);
      await loadData();
      closeReservationForm();
      navigate('/reservations');
    } catch (err) {
      const detail = err.response?.data?.message || 'Failed to create reservation. Please try again.';
      setReservationError(detail);
    }
  };

  const askRecommendation = () => {
    if (!navigator.geolocation) {
      setMessage('Geolocation is unavailable in this browser.');
      return;
    }
    navigator.geolocation.getCurrentPosition(async (position) => {
      try {
        const baseUrl = getApiBaseUrl(region);
        const zone = spots[0]?.zone || 'Central';
        const res = await apiClient.get(`${baseUrl}/api/ai/recommend`, {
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

  const getDistanceMeters = (lat1, lng1, lat2, lng2) => {
    const toRad = (value) => value * Math.PI / 180;
    const R = 6371e3;
    const phi1 = toRad(lat1);
    const phi2 = toRad(lat2);
    const deltaPhi = toRad(lat2 - lat1);
    const deltaLambda = toRad(lng2 - lng1);
    const a = Math.sin(deltaPhi / 2) * Math.sin(deltaPhi / 2)
      + Math.cos(phi1) * Math.cos(phi2)
      * Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2);
    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    return R * c;
  };

  const findNearestAvailableSpot = () => {
    if (!navigator.geolocation) {
      setMessage('Geolocation is unavailable in this browser.');
      return;
    }
    setSearchLoading(true);
    navigator.geolocation.getCurrentPosition((position) => {
      const userLat = position.coords.latitude;
      const userLng = position.coords.longitude;
      setUserLocation({ lat: userLat, lng: userLng });

      const availableSpots = spots.filter(spot => spot.availableCount > 0);
      if (availableSpots.length === 0) {
        setMessage('No available parking spots found nearby.');
        setNearbySpot(null);
        setSearchLoading(false);
        return;
      }

      const closest = availableSpots.reduce((best, spot) => {
        const distance = getDistanceMeters(userLat, userLng, spot.latitude, spot.longitude);
        return (!best || distance < best.distance)
          ? { spot, distance }
          : best;
      }, null);

      if (closest) {
        setNearbySpot({ ...closest.spot, distance: Math.round(closest.distance) });
        setMessage(`Nearest available spot is ${closest.spot.spotId}, about ${Math.round(closest.distance)} meters away.`);
      } else {
        setMessage('No available parking spots found nearby.');
        setNearbySpot(null);
      }
      setSearchLoading(false);
    }, () => {
      setMessage('Location permission required to find nearby parking.');
      setSearchLoading(false);
    });
  };

  return (
    <div className="dashboard-page">
      <header className="dashboard-header">
        <div>
          <h2 className="dashboard-title">Dashboard</h2>
          {user && <p className="dashboard-subtitle">Welcome, {user.username || user.email || 'Guest'}</p>}
          <p className="dashboard-subtitle">Routed region: {region}</p>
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
        <MapView
          spots={spots}
          recommendation={recommendation}
          nearbySpot={nearbySpot}
          userLocation={userLocation}
          onReserve={openReservationForm}
        />
      </section>

      <section className="card">
        <div className="section-heading">
          <div>
            <h3>Parking Spots</h3>
            <p className="section-subtitle">Reserve a spot with a single click.</p>
          </div>
          <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
            <button className="secondary-button" onClick={findNearestAvailableSpot} disabled={searchLoading}>
              {searchLoading ? 'Finding nearby...' : 'Find nearest available'}
            </button>
            <button className="primary-button" onClick={askRecommendation}>Get AI Recommendation</button>
          </div>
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
                onClick={() => spot.availableCount > 0 ? openReservationForm(spot) : handleWatchSpot(spot)}
                disabled={spot.availableCount === 0 && (watchedSpotIds.has(spot.id) || watchLoadingSpotId === spot.id)}
              >
                {spot.availableCount > 0
                  ? 'Reserve'
                  : (watchLoadingSpotId === spot.id
                    ? 'Saving...'
                    : (watchedSpotIds.has(spot.id) ? 'Watching' : 'Notify me'))}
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

      {nearbySpot && (
        <section className="card recommendation-card">
          <h3>Nearest available spot</h3>
          <div className="recommendation-content">
            <p><strong>Spot:</strong> {nearbySpot.spotId}</p>
            <p><strong>Zone:</strong> {nearbySpot.zone}</p>
            <p><strong>Distance:</strong> {nearbySpot.distance} m</p>
            <p><strong>Availability:</strong> {nearbySpot.availableCount}/{nearbySpot.capacity} free</p>
            <button className="primary-button" onClick={() => openReservationForm(nearbySpot)}>
              Reserve nearest spot
            </button>
          </div>
        </section>
      )}

      {recommendation && (
        <section className="card recommendation-card">
          <h3>AI Recommendation</h3>
          <div className="recommendation-content">
            <p><strong>Spot:</strong> {recommendation.recommendedSpotId}</p>
            <p><strong>Confidence:</strong> {recommendation.confidence}</p>
            <p><strong>Zone:</strong> {recommendation.zone}</p>
            {recommendation.distanceMeters != null && (
              <p><strong>Distance:</strong> {recommendation.distanceMeters} m</p>
            )}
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

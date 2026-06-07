import React, { useCallback, useContext, useEffect, useState } from 'react';
import apiClient from './apiClient';
import { getApiBaseUrl } from './config';
import { RegionContext } from './RegionContext';
import { fallbackSpots } from './spotData';

function Reservations() {
  const [reservations, setReservations] = useState([]);
  const [spots, setSpots] = useState([]);
  const [message, setMessage] = useState('');
  const [cancelingId, setCancelingId] = useState(null);

  const { region } = useContext(RegionContext);

  const shouldRefreshReservations = (reason) => {
    const allowedReasons = new Set([
      'reservation-created',
      'reservation-canceled',
      'parking-spot-created',
      'parking-spot-updated',
      'parking-spot-deleted'
    ]);
    return allowedReasons.has(reason);
  };

  const loadReservations = useCallback(async () => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) return;
    const user = JSON.parse(saved);
    const baseUrl = getApiBaseUrl(region);

    const [reservationsRes, spotsRes] = await Promise.allSettled([
      apiClient.get(`${baseUrl}/api/reservations`, { params: { userId: user.id } }),
      apiClient.get(`${baseUrl}/api/parking-spots`)
    ]);

    if (reservationsRes.status === 'fulfilled') {
      setReservations(reservationsRes.value.data || []);
    } else {
      throw reservationsRes.reason;
    }

    if (spotsRes.status === 'fulfilled') {
      setSpots([...fallbackSpots, ...(spotsRes.value.data || [])]);
    } else {
      setSpots(fallbackSpots);
    }
  }, [region]);

  useEffect(() => {
    (async () => {
      try {
        await loadReservations();
      } catch (err) {
        setMessage('Unable to load reservations. Please check backend connection.');
      }
    })();
  }, [region, loadReservations]);

  useEffect(() => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) return;
    const user = JSON.parse(saved);

    const baseUrl = getApiBaseUrl(region);
    const streamUrl = `${baseUrl}/api/stream?userId=${user.id}${user.token ? `&token=${encodeURIComponent(user.token)}` : ''}`;
    const stream = new EventSource(streamUrl);
    const refreshHandler = (event) => {
      try {
        const payload = JSON.parse(event.data);
        if (shouldRefreshReservations(payload.reason)) {
          loadReservations();
        }
      } catch {
        loadReservations();
      }
    };

    stream.addEventListener('refresh', refreshHandler);
    stream.onerror = () => {
      // Keep UI usable; stream auto-reconnects by default.
    };

    return () => {
      stream.removeEventListener('refresh', refreshHandler);
      stream.close();
    };
  }, [region, loadReservations]);

  const handleCancelReservation = async (reservation) => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) return;

    const shouldCancel = window.confirm('Cancel this reservation? This will release the spot.');
    if (!shouldCancel) return;

    setCancelingId(reservation.id);
    setMessage('');
    try {
      const baseUrl = getApiBaseUrl(region);
      await apiClient.delete(`${baseUrl}/api/reservations/${reservation.id}`);
      await loadReservations();
      setMessage('Reservation canceled. Spot availability has been updated.');
    } catch (err) {
      const detail = err.response?.data?.message || 'Unable to cancel reservation.';
      setMessage(detail);
    } finally {
      setCancelingId(null);
    }
  };

  const spotMap = spots.reduce((map, spot) => {
    map[spot.id] = spot;
    return map;
  }, {});

  const formatTime = (isoString) => {
    const date = new Date(isoString);
    return {
      date: date.toLocaleDateString(),
      time: date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      full: date.toLocaleString()
    };
  };

  const renderReservation = (reservation) => {
    const spot = spotMap[reservation.parkingSpotId];
    const start = formatTime(reservation.startTime);
    const end = formatTime(reservation.endTime);
    const now = new Date();
    const startDate = new Date(reservation.startTime);
    const endDate = new Date(reservation.endTime);
    const status = now < startDate ? 'Upcoming' : now <= endDate ? 'Active' : 'Expired';
    const isCancelable = status !== 'Expired';
    const durationMs = endDate - startDate;
    const durationHours = Math.floor(durationMs / (1000 * 60 * 60));
    const durationMinutes = Math.max(0, Math.floor((durationMs % (1000 * 60 * 60)) / (1000 * 60)));

    return (
      <li key={reservation.id} className="reservation-card">
        <div className="reservation-header">
          <div>
            <h4>{spot?.spotId || `Spot ${reservation.parkingSpotId}`}</h4>
            <p className="reservation-meta">{spot?.location ? `${spot.location} • ${spot.zone} zone` : (spot?.zone ? `${spot.zone} zone` : 'Parking reservation')}</p>
          </div>
          <span className={`reservation-status reservation-${status.toLowerCase()}`}>{status}</span>
        </div>

        <div className="reservation-detail-grid">
          <div>
            <span className="detail-title">Start</span>
            <p>{start.date} · {start.time}</p>
          </div>
          <div>
            <span className="detail-title">End</span>
            <p>{end.date} · {end.time}</p>
          </div>
          <div>
            <span className="detail-title">Duration</span>
            <p>{durationHours}h {durationMinutes}m</p>
          </div>
          {spot && (
            <div>
              <span className="detail-title">Rate</span>
              <p>{spot.hourlyRate.toFixed(2)} RON/h</p>
            </div>
          )}
        </div>

        <div className="reservation-footer">
          <span>Reservation ID: {reservation.id}</span>
          <div className="reservation-footer-actions">
            <span>Created for user ID: {reservation.userId}</span>
            {isCancelable && (
              <button
                type="button"
                className="tertiary-button reservation-cancel-button"
                onClick={() => handleCancelReservation(reservation)}
                disabled={cancelingId === reservation.id}
              >
                {cancelingId === reservation.id ? 'Canceling...' : 'Cancel reservation'}
              </button>
            )}
          </div>
        </div>
      </li>
    );
  };

  return (
    <div className="card">
      <h3>Your Reservations</h3>
      {message && <div className="alert-message">{message}</div>}
      {reservations.length === 0 ? (
        <p className="empty-state">No reservations yet.</p>
      ) : (
        <ul className="reservation-list">
          {reservations.map(renderReservation)}
        </ul>
      )}
    </div>
  );
}

export default Reservations;

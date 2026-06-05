import React, { useContext, useEffect, useState } from 'react';
import axios from 'axios';
import { getApiBaseUrl } from './config';
import { RegionContext } from './RegionContext';

function Admin() {
  const [metrics, setMetrics] = useState(null);
  const [error, setError] = useState('');
  const { region } = useContext(RegionContext);

  useEffect(() => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) return;

    const user = JSON.parse(saved);
    if (user.role !== 'ADMIN') {
      setError('Admin access required.');
      return;
    }

    (async () => {
      try {
        const baseUrl = getApiBaseUrl(region);
        const res = await axios.get(`${baseUrl}/api/admin/metrics`, {
          headers: {
            Authorization: `Bearer ${user.token}`
          }
        });
        setMetrics(res.data);
      } catch (err) {
        const detail = err.response?.data?.message || err.message || 'Failed to load admin metrics.';
        setError(detail);
      }
    })();
  }, [region]);

  return (
    <div className="card">
      <h3>Admin Dashboard</h3>
      <p className="section-subtitle">System monitoring overview.</p>
      {error && <div className="alert-message">{error}</div>}
      {!error && !metrics && <p className="empty-state">Loading metrics...</p>}
      {metrics && (
        <div className="admin-metrics-grid">
          <div className="admin-metric-card">
            <span className="admin-metric-label">Parking Spots</span>
            <strong>{metrics.totalParkingSpots}</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Total Capacity</span>
            <strong>{metrics.totalCapacity}</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Available</span>
            <strong>{metrics.totalAvailable}</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Occupied</span>
            <strong>{metrics.totalOccupied}</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Occupancy Rate</span>
            <strong>{metrics.occupancyRate}%</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Reservations</span>
            <strong>{metrics.totalReservations}</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Users</span>
            <strong>{metrics.totalUsers}</strong>
          </div>
          <div className="admin-metric-card">
            <span className="admin-metric-label">Notifications</span>
            <strong>{metrics.totalNotifications}</strong>
          </div>
        </div>
      )}
    </div>
  );
}

export default Admin;

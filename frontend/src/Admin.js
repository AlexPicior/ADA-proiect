import React, { useCallback, useContext, useEffect, useState } from 'react';
import apiClient from './apiClient';
import { getApiBaseUrl } from './config';
import { RegionContext } from './RegionContext';

function Admin() {
  const [metrics, setMetrics] = useState(null);
  const [syncStatus, setSyncStatus] = useState(null);
  const [peerBaseUrl, setPeerBaseUrl] = useState('');
  const [peerBearerToken, setPeerBearerToken] = useState('');
  const [syncResult, setSyncResult] = useState(null);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState('');
  const { region } = useContext(RegionContext);

  const loadAdminData = useCallback(async () => {
    const saved = localStorage.getItem('parkingUser');
    if (!saved) return;
    const user = JSON.parse(saved);

    if (user.role !== 'ADMIN') {
      setError('Admin access required.');
      return;
    }

    try {
      const baseUrl = getApiBaseUrl(region);
      const [metricsRes, syncRes] = await Promise.allSettled([
        apiClient.get(`${baseUrl}/api/admin/metrics`),
        apiClient.get(`${baseUrl}/api/sync/status`)
      ]);

      if (metricsRes.status === 'fulfilled') {
        setMetrics(metricsRes.value.data);
      } else {
        throw metricsRes.reason;
      }

      if (syncRes.status === 'fulfilled') {
        setSyncStatus(syncRes.value.data);
      } else {
        setSyncStatus(null);
      }
    } catch (err) {
      const detail = err.response?.data?.message || err.message || 'Failed to load admin dashboard.';
      setError(detail);
    }
  }, [region]);

  useEffect(() => {
    loadAdminData();
  }, [loadAdminData]);

  const handleSyncWithPeer = async () => {
    setSyncResult(null);
    setSyncing(true);
    setError('');

    try {
      const baseUrl = getApiBaseUrl(region);
      const payload = {
        peerBaseUrl: peerBaseUrl.trim(),
        peerBearerToken: peerBearerToken.trim() || null,
        sourceNode: `admin-${region}`
      };
      const res = await apiClient.post(`${baseUrl}/api/sync/with-peer`, payload);
      setSyncResult(res.data);
      await loadAdminData();
    } catch (err) {
      const detail = err.response?.data?.message || err.message || 'Failed to sync with peer.';
      setError(detail);
    } finally {
      setSyncing(false);
    }
  };

  return (
    <div className="card">
      <h3>Admin Dashboard</h3>
      <p className="section-subtitle">System monitoring and distributed sync overview.</p>
      {error && <div className="alert-message">{error}</div>}
      {!error && !metrics && <p className="empty-state">Loading metrics...</p>}
      {metrics && (
        <>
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

          <section className="admin-sync-panel">
            <h4>Distributed Sync Status</h4>
            {syncStatus ? (
              <div className="admin-sync-grid">
                <div className="admin-metric-card">
                  <span className="admin-metric-label">Sync Requests</span>
                  <strong>{syncStatus.totalSyncRequests}</strong>
                </div>
                <div className="admin-metric-card">
                  <span className="admin-metric-label">Successful</span>
                  <strong>{syncStatus.successfulSyncRequests}</strong>
                </div>
                <div className="admin-metric-card">
                  <span className="admin-metric-label">Duplicates</span>
                  <strong>{syncStatus.duplicateSyncRequests}</strong>
                </div>
                <div className="admin-metric-card">
                  <span className="admin-metric-label">Processed IDs</span>
                  <strong>{syncStatus.processedOperationIds}</strong>
                </div>
                <div className="admin-metric-card">
                  <span className="admin-metric-label">Last Sync</span>
                  <strong>{new Date(syncStatus.reportedAt).toLocaleString()}</strong>
                </div>
              </div>
            ) : (
              <p className="empty-state">Unable to load sync status.</p>
            )}

            <div className="admin-sync-actions">
              <label>
                Peer base URL
                <input
                  type="text"
                  value={peerBaseUrl}
                  onChange={(e) => setPeerBaseUrl(e.target.value)}
                  placeholder="https://peer.example.com"
                />
              </label>
              <label>
                Peer admin token (optional)
                <input
                  type="text"
                  value={peerBearerToken}
                  onChange={(e) => setPeerBearerToken(e.target.value)}
                  placeholder="Bearer token for peer auth"
                />
              </label>
              <button
                type="button"
                className="primary-button"
                onClick={handleSyncWithPeer}
                disabled={!peerBaseUrl.trim() || syncing}
              >
                {syncing ? 'Syncing...' : 'Sync with Peer'}
              </button>
            </div>

            {syncResult && (
              <div className="admin-sync-result">
                <h5>Last sync result</h5>
                <pre>{JSON.stringify(syncResult, null, 2)}</pre>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}

export default Admin;

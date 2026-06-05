import React, { useState, useRef, useEffect } from 'react';
import { GoogleMap, Marker, InfoWindow, useJsApiLoader } from '@react-google-maps/api';

const containerStyle = {
  width: '100%',
  height: '400px'
};

const zoneColorMap = {
  'CENTRAL': '#2563eb',
  'OLD TOWN': '#f59e0b',
  'RIVERSIDE': '#10b981',
  'UNIVERSITY': '#8b5cf6',
  'STATION': '#ec4899',
  'UVT-AREA': '#8b5cf6',
  default: '#6b7280'
};

function MapView({ spots = [], recommendation, onReserve }) {
  const { isLoaded } = useJsApiLoader({
    googleMapsApiKey: 'AIzaSyD-ed1waeYdKWmys8bT_e3W9Iuo2yAiZ4s'
  });
  const [selectedSpot, setSelectedSpot] = useState(null);
  const mapRef = useRef(null);

  const center = spots.length > 0
    ? { lat: spots[0].latitude, lng: spots[0].longitude }
    : { lat: 45.7489, lng: 21.2087 };

  useEffect(() => {
    if (!mapRef.current || spots.length === 0) return;

    const bounds = new window.google.maps.LatLngBounds();
    spots.forEach(spot => bounds.extend({ lat: spot.latitude, lng: spot.longitude }));
    mapRef.current.fitBounds(bounds);
  }, [spots]);

  const handleMarkerClick = (spot) => {
    setSelectedSpot(spot);
  };

  const zones = Array.from(new Set(spots.map(spot => spot.zone).filter(Boolean)));
  return isLoaded ? (
    <div className="map-container">
      <GoogleMap
        mapContainerStyle={containerStyle}
        center={center}
        zoom={14}
        onLoad={map => { mapRef.current = map; }}
      >
        {spots.map(spot => {
          const markerColor = spot.availableCount > 0 ? '#16a34a' : '#ef4444';
          const strokeColor = zoneColorMap[spot.zone?.toUpperCase()] || zoneColorMap.default;
          return (
            <Marker
              key={spot.id}
              position={{ lat: spot.latitude, lng: spot.longitude }}
              title={`${spot.spotId} · ${spot.zone}`}
              icon={{
                path: window.google.maps.SymbolPath.CIRCLE,
                fillColor: markerColor,
                fillOpacity: 1,
                strokeColor,
                strokeWeight: 5,
                scale: 14,
                labelOrigin: new window.google.maps.Point(0, 0)
              }}
              label={{
                text: spot.spotId ? spot.spotId.slice(0, 3) : 'P',
                color: '#ffffff',
                fontSize: '12px',
                fontWeight: '700'
              }}
              optimized={false}
              onClick={() => handleMarkerClick(spot)}
            />
          );
        })}

        {recommendation && recommendation.lat && recommendation.lng && (
          <Marker
            position={{ lat: recommendation.lat, lng: recommendation.lng }}
            label="R"
            icon={{
              path: 'M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7z',
              fillColor: '#ef4444',
              fillOpacity: 0.85,
              strokeWeight: 0,
              scale: 1.3,
            }}
          />
        )}

        {selectedSpot && (
          <InfoWindow
            position={{ lat: selectedSpot.latitude, lng: selectedSpot.longitude }}
            onCloseClick={() => setSelectedSpot(null)}
          >
            <div style={{ maxWidth: 260, lineHeight: 1.5 }}>
              <strong>{selectedSpot.spotId}</strong>
              <p style={{ margin: '8px 0 4px' }}>
                Zone: {selectedSpot.zone}
              </p>
              <p style={{ margin: '4px 0' }}>
                {selectedSpot.status} — {selectedSpot.availableCount}/{selectedSpot.totalCount} free
              </p>
              <button
                className="primary-button"
                style={{ width: '100%', marginTop: '10px' }}
                onClick={() => {
                  if (onReserve) onReserve(selectedSpot);
                  setSelectedSpot(null);
                }}
                disabled={selectedSpot.availableCount === 0}
              >
                {selectedSpot.availableCount === 0 ? 'No spots left' : 'Reserve this spot'}
              </button>
            </div>
          </InfoWindow>
        )}
      </GoogleMap>
      <div className="map-legend">
        <div className="legend-title">Parking Map Legend</div>
        <div className="legend-item">
          <span className="legend-swatch" style={{ background: '#16a34a' }} />
          <span className="legend-label">Available spot</span>
        </div>
        <div className="legend-item">
          <span className="legend-swatch" style={{ background: '#ef4444' }} />
          <span className="legend-label">Full / unavailable</span>
        </div>
        {zones.length > 0 && (
          <>
            <div className="legend-section">Zone colors</div>
            {zones.map(zone => (
              <div key={zone} className="legend-item">
                <span className="legend-swatch square" style={{ background: zoneColorMap[zone] || zoneColorMap.default }} />
                <span className="legend-label">{zone}</span>
              </div>
            ))}
          </>
        )}
      </div>
    </div>
  ) : <div>Loading Map...</div>;
}

export default MapView;

import React from 'react';
import { GoogleMap, Marker, useJsApiLoader } from '@react-google-maps/api';

const containerStyle = {
  width: '100%',
  height: '400px'
};

function MapView({ spots = [], recommendation }) {
  const { isLoaded } = useJsApiLoader({
    googleMapsApiKey: 'AIzaSyD-ed1waeYdKWmys8bT_e3W9Iuo2yAiZ4s'
  });

  const center = spots.length > 0
    ? { lat: spots[0].latitude, lng: spots[0].longitude }
    : { lat: 45.7489, lng: 21.2087 };

  return isLoaded ? (
    <GoogleMap mapContainerStyle={containerStyle} center={center} zoom={14}>
      {spots.map(spot => (
        <Marker
          key={spot.id}
          position={{ lat: spot.latitude, lng: spot.longitude }}
          label={spot.spotId}
        />
      ))}
      {recommendation && recommendation.lat && recommendation.lng && (
        <Marker
          position={{ lat: recommendation.lat, lng: recommendation.lng }}
          label="R"
          icon={{
            path: 'M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7z',
            fillColor: '#ff0000',
            fillOpacity: 0.8,
            strokeWeight: 0,
            scale: 1.5,
          }}
        />
      )}
    </GoogleMap>
  ) : <div>Loading Map...</div>;
}

export default MapView;

import React from 'react';
import { GoogleMap, Marker, useJsApiLoader } from '@react-google-maps/api';

const containerStyle = {
  width: '100%',
  height: '400px'
};

const center = {
  lat: 45.7489,
  lng: 21.2087
};

function MapView() {
  const { isLoaded } = useJsApiLoader({
    googleMapsApiKey: 'AIzaSyD-ed1waeYdKWmys8bT_e3W9Iuo2yAiZ4s' // Replace with your key
  });
  return isLoaded ? (
    <GoogleMap mapContainerStyle={containerStyle} center={center} zoom={15}>
      <Marker position={center} />
    </GoogleMap>
  ) : <div>Loading Map...</div>;
}

export default MapView;

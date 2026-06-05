export const regionOptions = [
  { value: 'central', label: 'Central Region' },
  { value: 'north', label: 'North Region' }
];

export const defaultRegion = 'central';

const gatewayUrl = process.env.REACT_APP_GATEWAY_URL
  ? process.env.REACT_APP_GATEWAY_URL.replace(/\/$/, '')
  : '';

const regionMap = {
  central: process.env.REACT_APP_API_URL_CENTRAL || (gatewayUrl ? `${gatewayUrl}/central` : 'http://localhost:8080'),
  north: process.env.REACT_APP_API_URL_NORTH || (gatewayUrl ? `${gatewayUrl}/north` : 'http://localhost:8081')
};

export const resolveRegionByCoordinates = (latitude, longitude) => {
  if (typeof latitude !== 'number' || typeof longitude !== 'number') {
    return defaultRegion;
  }

  // Simple split for demo deployment: northern city side routes to north backend.
  return latitude >= 45.77 ? 'north' : 'central';
};

export const getApiBaseUrl = (region) => {
  const url = regionMap[region] || regionMap.central;
  return url.replace(/\/$/, '');
};

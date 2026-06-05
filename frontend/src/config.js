export const regionOptions = [
  { value: 'central', label: 'Central Region' },
  { value: 'north', label: 'North Region' }
];

export const defaultRegion = localStorage.getItem('parkingRegion') || 'central';

const regionMap = {
  central: 'http://localhost:8080',
  north: 'http://localhost:8081'
};

export const getApiBaseUrl = (region) => {
  const url = regionMap[region] || regionMap.central;
  return url.replace(/\/$/, '');
};

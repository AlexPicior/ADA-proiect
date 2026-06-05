import React, { useContext, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import apiClient from './apiClient';
import { getApiBaseUrl } from './config';
import { RegionContext } from './RegionContext';

function Login() {
  const navigate = useNavigate();
  const [account, setAccount] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { region, setRegion } = useContext(RegionContext);

  useEffect(() => {
    const saved = localStorage.getItem('parkingUser');
    if (saved) {
      navigate('/dashboard');
    }
  }, [navigate]);

  const unique = (items) => Array.from(new Set(items.filter(Boolean)));

  const buildLoginCandidates = () => {
    const sameOrigin = window.location.origin;
    return unique([
      getApiBaseUrl(region),
      getApiBaseUrl('central'),
      'http://localhost:8080',
      `${sameOrigin}/central`,
      sameOrigin
    ]);
  };

  const inferRegionFromBaseUrl = (baseUrl) => {
    if (baseUrl.includes('/north') || baseUrl.includes(':8081')) {
      return 'north';
    }
    return 'central';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    const candidates = buildLoginCandidates();
    let lastError = null;

    for (const baseUrl of candidates) {
      try {
        const response = await apiClient.post(`${baseUrl}/api/users/login`, {
          email: account,
          password
        });
        const user = response.data;
        const resolvedRegion = inferRegionFromBaseUrl(baseUrl);
        setRegion(resolvedRegion);
        localStorage.setItem('parkingRegion', resolvedRegion);
        localStorage.setItem('parkingUser', JSON.stringify({
          ...user,
          displayName: user.username || user.email || 'Guest'
        }));
        navigate('/dashboard');
        return;
      } catch (err) {
        lastError = err;
        if (err.response?.status === 401) {
          break;
        }
      }
    }

    if (lastError) {
      if (lastError.response && lastError.response.status === 401) {
        setError('Use account admin or user with the correct password.');
      } else if (lastError.response) {
        setError(`Backend error ${lastError.response.status}: ${lastError.response.statusText}`);
      } else {
        setError('Unable to reach backend. Start backend on port 8080 or run the HTTPS gateway on 8443.');
      }
      return;
    }

    setError('Unable to reach backend. Start backend on port 8080 or run the HTTPS gateway on 8443.');
  };

  return (
    <div className="login-container">
      <div className="login-panel">
        <h2 className="form-title">Welcome Back</h2>
        <p className="form-subtitle">
          Use account <strong>admin</strong> or <strong>user</strong> with the same password as your username.
        </p>
        <form className="login-form" onSubmit={handleSubmit}>
          <label className="form-label">
            Account
            <input
              className="text-input"
              type="text"
              value={account}
              onChange={(e) => setAccount(e.target.value)}
              placeholder="admin or user"
              required
            />
          </label>
          <label className="form-label">
            Password
            <input
              className="text-input"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </label>
          {error && <p className="alert-text">{error}</p>}
          <button className="primary-button" type="submit">
            Log in
          </button>
        </form>
      </div>
    </div>
  );
}

export default Login;

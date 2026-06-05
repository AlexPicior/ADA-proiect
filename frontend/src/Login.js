import React, { useContext, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { getApiBaseUrl } from './config';
import { RegionContext } from './RegionContext';

function Login() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [registerMode, setRegisterMode] = useState(false);
  const { region } = useContext(RegionContext);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const endpoint = registerMode ? '/api/users/register' : '/api/users/login';
      const response = await axios.post(`${getApiBaseUrl(region)}${endpoint}`, { email, password });
      const user = response.data;
      localStorage.setItem('parkingUser', JSON.stringify({
        ...user,
        displayName: user.username || user.email || 'Guest'
      }));
      navigate('/dashboard');
    } catch (err) {
      if (err.response && err.response.status === 401) {
        setError('Invalid email or password.');
      } else if (err.response && err.response.status === 409) {
        setError('Email already registered. Please log in.');
      } else if (err.response) {
        setError(`Backend error ${err.response.status}: ${err.response.statusText}`);
      } else {
        setError(`Unable to reach the backend. ${err.message}`);
      }
    }
  };

  return (
    <div className="login-container">
      <div className="login-panel">
        <h2 className="form-title">{registerMode ? 'Create Account' : 'Welcome Back'}</h2>
        <p className="form-subtitle">
          {registerMode ? 'Register a new parking account.' : 'Log in to access parking reservations and recommendations.'}
        </p>
        <form className="login-form" onSubmit={handleSubmit}>
          <label className="form-label">
            Email
            <input
              className="text-input"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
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
            {registerMode ? 'Create account' : 'Log in'}
          </button>
        </form>
        <button
          type="button"
          className="tertiary-button"
          onClick={() => setRegisterMode(!registerMode)}
        >
          {registerMode ? 'Already have an account?' : 'Create a new account'}
        </button>
      </div>
    </div>
  );
}

export default Login;

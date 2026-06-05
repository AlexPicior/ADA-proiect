import React, { useContext } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { RegionContext } from './RegionContext';
import { regionOptions } from './config';

function NavBar() {
  const navigate = useNavigate();
  const saved = localStorage.getItem('parkingUser');
  const user = saved ? JSON.parse(saved) : null;

  const handleLogout = () => {
    localStorage.removeItem('parkingUser');
    navigate('/');
  };

  const { region, setRegion } = useContext(RegionContext);

  return (
    <nav className="app-navbar">
      <div className="nav-left">
        <Link to="/dashboard" className="nav-brand">
          <img src="/logo.png" alt="Smart Parking Finder" className="nav-logo" width="110" height="110" />
          <span style={{marginLeft:8}}>Smart Parking Finder</span>
        </Link>
        <Link to="/dashboard" className="nav-link">Dashboard</Link>
        <Link to="/reservations" className="nav-link">Reservations</Link>
      </div>
      <div className="nav-center">
        <label className="region-select-label" htmlFor="region-select">Region:</label>
        <select
          id="region-select"
          value={region}
          onChange={(e) => setRegion(e.target.value)}
          className="region-select"
        >
          {regionOptions.map(option => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </div>
      <div className="nav-right">
        {user && <span className="nav-user">Hi, {user.username || user.email}</span>}
        <Link to="/profile" className="nav-link">Profile</Link>
        <button className="nav-logout" onClick={handleLogout}>Logout</button>
      </div>
    </nav>
  );
}

export default NavBar;

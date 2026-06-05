import React from 'react';
import { Link, useNavigate } from 'react-router-dom';

function NavBar() {
  const navigate = useNavigate();
  const saved = localStorage.getItem('parkingUser');
  const user = saved ? JSON.parse(saved) : null;

  const handleLogout = () => {
    localStorage.removeItem('parkingUser');
    localStorage.removeItem('parkingRegion');
    navigate('/');
  };

  return (
    <nav className="app-navbar">
      <div className="nav-left">
        <Link to="/dashboard" className="nav-brand">
          <img src="/logo.png" alt="Smart Parking Finder" className="nav-logo" width="110" height="110" />
          <span style={{marginLeft:8}}>Smart Parking Finder</span>
        </Link>
        <Link to="/dashboard" className="nav-link">Dashboard</Link>
        <Link to="/reservations" className="nav-link">Reservations</Link>
        {user?.role === 'ADMIN' && <Link to="/admin" className="nav-link">Admin</Link>}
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

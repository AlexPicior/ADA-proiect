import React from 'react';
import { useNavigate } from 'react-router-dom';

function Profile() {
  const navigate = useNavigate();
  const saved = localStorage.getItem('parkingUser');
  const user = saved ? JSON.parse(saved) : null;

  const handleLogout = () => {
    localStorage.removeItem('parkingUser');
    localStorage.removeItem('parkingRegion');
    navigate('/');
  };

  return (
    <div className="card">
      <h3>Profile</h3>
      {user ? (
        <div>
          <p><strong>Username:</strong> {user.username || user.displayName || 'Guest'}</p>
          <p><strong>Email:</strong> {user.email}</p>
        </div>
      ) : (
        <p>No profile information available.</p>
      )}
      <div style={{marginTop:16}}>
        <button className="secondary-button" onClick={handleLogout}>Logout</button>
      </div>
    </div>
  );
}

export default Profile;

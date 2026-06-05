import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Dashboard from './Dashboard';
import Login from './Login';
import './App.css';
import NavBar from './NavBar';
import Profile from './Profile';
import Reservations from './Reservations';
import Admin from './Admin';
import { RegionProvider } from './RegionContext';

function Protected({ children }) {
  const saved = localStorage.getItem('parkingUser');
  if (!saved) return <Navigate to="/" replace />;
  return (
    <div>
      <NavBar />
      <div style={{ paddingTop: 18 }}>
        {children}
      </div>
    </div>
  );
}

function AdminProtected({ children }) {
  const saved = localStorage.getItem('parkingUser');
  if (!saved) return <Navigate to="/" replace />;

  const user = JSON.parse(saved);
  if (user.role !== 'ADMIN') return <Navigate to="/dashboard" replace />;

  return (
    <div>
      <NavBar />
      <div style={{ paddingTop: 18 }}>
        {children}
      </div>
    </div>
  );
}

function App() {
  return (
    <RegionProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<Login />} />
          <Route path="/dashboard" element={<Protected><Dashboard /></Protected>} />
          <Route path="/reservations" element={<Protected><Reservations /></Protected>} />
          <Route path="/profile" element={<Protected><Profile /></Protected>} />
          <Route path="/admin" element={<AdminProtected><Admin /></AdminProtected>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </RegionProvider>
  );
}

export default App;

import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';

export default function Home() {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    const storedUser = JSON.parse(localStorage.getItem('user'));
    const storedToken = localStorage.getItem('token');
    
    if (!storedToken) {
      navigate('/login');
    } else {
      setUser(storedUser);
      setToken(storedToken);
    }
  }, [navigate]);

  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    navigate('/login');
  };

  if (!user) return <p>Loading...</p>;

  return (
    <div style={{ padding: '20px' }}>
      <h1>Welcome, {user.name}!</h1>
      <p><strong>Email:</strong> {user.email}</p>
      <p><strong>Role:</strong> {user.role}</p>
      
      <div style={{ marginTop: '20px', padding: '10px', backgroundColor: '#f0f0f0', borderRadius: '5px' }}>
        <h3>Your JWT Token:</h3>
        <p style={{ wordBreak: 'break-all', fontSize: '12px', backgroundColor: '#fff', padding: '10px', borderRadius: '3px' }}>
          {token}
        </p>
        <button
          onClick={() => navigator.clipboard.writeText(token)}
          style={{ padding: '8px 15px', cursor: 'pointer' }}
        >
          Copy Token
        </button>
      </div>
      
      <button
        onClick={handleLogout}
        style={{ marginTop: '20px', padding: '10px 20px', backgroundColor: '#ff6b6b', color: 'white', border: 'none', borderRadius: '3px', cursor: 'pointer' }}
      >
        Logout
      </button>
    </div>
  );
}
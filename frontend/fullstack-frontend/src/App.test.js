import { render, screen } from '@testing-library/react';
import App from './App';

beforeEach(() => {
  localStorage.clear();
  window.history.replaceState({}, '', '/login');
});

test('renders the sign-in screen', () => {
  render(<App />);
  expect(screen.getByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
});

test('redirects unauthenticated learners to sign in', () => {
  window.history.replaceState({}, '', '/dashboard');
  render(<App />);
  expect(screen.getByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
});

test('redirects a learner away from the reviewer dashboard', () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({ role: 'LEARNER' }));
  window.history.replaceState({}, '', '/reviewer');
  render(<App />);
  expect(screen.getByRole('heading', { name: /access denied/i })).toBeInTheDocument();
});

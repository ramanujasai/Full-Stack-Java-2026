import { fireEvent, render, screen } from '@testing-library/react';
import App from './App';
import api from './services/api';

jest.mock('./services/api', () => {
  const actual = jest.requireActual('./services/api');
  return {
    __esModule: true,
    ...actual,
    default: {
      get: jest.fn(),
      post: jest.fn(),
      put: jest.fn(),
      patch: jest.fn(),
      delete: jest.fn(),
    },
  };
});

beforeEach(() => {
  localStorage.clear();
  sessionStorage.clear();
  jest.clearAllMocks();
  api.get.mockResolvedValue({
    data: {
      content: [
        {
          id: 1,
          title: 'Spring Boot Multi-Lang Guide',
          topic: 'Spring Boot',
          level: 'BEGINNER',
          durationMinutes: 25,
          lowBandwidth: true,
          accessibilityVerified: true,
          availableLanguages: ['te', 'hi', 'en'],
          variants: [
            { id: 10, languageCode: 'te', url: 'https://spring.io/te', fileSizeMb: 1.5, format: 'PDF', lowBandwidth: true },
          ],
        },
      ],
      totalElements: 25,
      totalPages: 2,
      currentPage: 0,
      size: 20,
    },
  });
  window.history.replaceState({}, '', '/');
});

test('defaults to the sign-in screen when not logged in', async () => {
  window.history.replaceState({}, '', '/');
  render(<App />);
  expect(await screen.findByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
});

test('redirects unauthenticated users away from discovery catalogue to sign in', async () => {
  window.history.replaceState({}, '', '/resources');
  render(<App />);
  expect(await screen.findByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
});

test('redirects unauthenticated learners to sign in', async () => {
  window.history.replaceState({}, '', '/dashboard');
  render(<App />);
  expect(await screen.findByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
});

test('redirects a learner away from the reviewer dashboard', async () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({ role: 'LEARNER' }));
  window.history.replaceState({}, '', '/reviewer');
  render(<App />);
  expect(await screen.findByRole('heading', { name: /access denied/i })).toBeInTheDocument();
});

test('redirects a contributor away from admin panel', async () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({ role: 'LEARNER,CONTRIBUTOR' }));
  window.history.replaceState({}, '', '/admin/users');
  render(<App />);
  expect(await screen.findByRole('heading', { name: /access denied/i })).toBeInTheDocument();
});

test('renders discovery badges and pagination when authenticated', async () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({ role: 'LEARNER', name: 'Priya' }));
  window.history.replaceState({}, '', '/resources');
  render(<App />);
  expect(await screen.findByText(/Spring Boot Multi-Lang Guide/i, {}, { timeout: 4000 })).toBeInTheDocument();
  expect(screen.getByText(/Available in: te, hi, en/i)).toBeInTheDocument();
  expect(screen.getByText(/Low bandwidth available/i)).toBeInTheDocument();
  expect(screen.getByRole('button', { name: /next page/i })).toBeEnabled();
  expect(await screen.findByRole('heading', { name: /learning sources/i })).toBeInTheDocument();
});

test('multi-role user sees role badge pills and stacked navigation items', async () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({
    name: 'Arjun',
    role: 'LEARNER,CONTRIBUTOR,REVIEWER',
  }));
  window.history.replaceState({}, '', '/resources');
  render(<App />);

  const rolesContainer = await screen.findByLabelText(/user roles/i, {}, { timeout: 4000 });
  expect(rolesContainer).toHaveTextContent('Learner');
  expect(rolesContainer).toHaveTextContent('Contributor');
  expect(rolesContainer).toHaveTextContent('Reviewer');

  expect(screen.getByRole('link', { name: /browse resources/i })).toBeInTheDocument();
  expect(screen.getByRole('link', { name: /my bookmarks/i })).toBeInTheDocument();
  expect(screen.getByRole('link', { name: /my enrollments/i })).toBeInTheDocument();
  expect(screen.getAllByRole('link', { name: /submit resource/i }).length).toBeGreaterThanOrEqual(1);
  expect(screen.getByRole('link', { name: /review queue/i })).toBeInTheDocument();
});

test('registration form enforces Learner checkbox and allows optional Contributor without Reviewer/Admin', async () => {
  window.history.replaceState({}, '', '/register');
  render(<App />);
  const learnerCheckbox = await screen.findByLabelText(/learner \(required\)/i, {}, { timeout: 4000 });
  const contributorCheckbox = screen.getByLabelText(/contributor \(submit resources/i);

  expect(learnerCheckbox).toBeChecked();
  expect(learnerCheckbox).toHaveAttribute('aria-disabled', 'true');
  expect(contributorCheckbox).not.toBeChecked();
  expect(screen.queryByText(/reviewer/i)).not.toBeInTheDocument();
  expect(screen.queryByText(/admin/i)).not.toBeInTheDocument();
});

test('contributor form allows adding variants and rejects duplicate languages', async () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({ role: 'LEARNER,CONTRIBUTOR', name: 'Arjun' }));
  window.history.replaceState({}, '', '/contributor');
  render(<App />);

  expect(await screen.findByRole('heading', { name: /submit a resource/i }, { timeout: 4000 })).toBeInTheDocument();

  fireEvent.change(screen.getByLabelText(/^title \*/i), { target: { value: 'Accessible Java' } });
  fireEvent.change(screen.getByLabelText(/^topic \*/i), { target: { value: 'Java' } });

  const addButton = screen.getByRole('button', { name: /\+ add another language/i });
  fireEvent.click(addButton);

  const languageSelects = screen.getAllByLabelText(/^language \*$/i);
  expect(languageSelects).toHaveLength(2);

  fireEvent.change(languageSelects[0], { target: { value: 'te' } });
  fireEvent.change(languageSelects[1], { target: { value: 'te' } });
  const urlInputs = screen.getAllByLabelText(/resource url \*/i);
  fireEvent.change(urlInputs[0], { target: { value: 'https://example.org/te1' } });
  fireEvent.change(urlInputs[1], { target: { value: 'https://example.org/te2' } });

  fireEvent.click(screen.getByRole('button', { name: /submit for review/i }));
  expect(await screen.findByRole('alert')).toHaveTextContent(/duplicate language code/i);
  expect(api.post).not.toHaveBeenCalled();
});

test('login detects role change from stored role, updates localStorage, and displays notice', async () => {
  localStorage.setItem('user', JSON.stringify({
    id: 4,
    name: 'Priya',
    email: 'learner@openpath.edu',
    role: 'LEARNER',
  }));
  api.post.mockResolvedValueOnce({
    data: {
      token: 'fresh-jwt',
      id: 4,
      name: 'Priya',
      email: 'learner@openpath.edu',
      role: 'LEARNER,CONTRIBUTOR',
      roles: ['LEARNER', 'CONTRIBUTOR'],
    },
  });

  window.history.replaceState({}, '', '/login');
  render(<App />);

  fireEvent.change(await screen.findByLabelText(/email address/i, {}, { timeout: 4000 }), {
    target: { value: 'learner@openpath.edu' },
  });
  fireEvent.change(screen.getByLabelText(/password/i), {
    target: { value: 'Learner@123' },
  });
  fireEvent.click(screen.getByRole('button', { name: /sign in to your account/i }));

  expect(await screen.findByText(/your roles were updated/i, {}, { timeout: 4000 })).toBeInTheDocument();
  const updatedUser = JSON.parse(localStorage.getItem('user'));
  expect(updatedUser.role).toBe('LEARNER,CONTRIBUTOR');
  expect(localStorage.getItem('token')).toBe('fresh-jwt');
});

test('forgot password button shows coming soon message', async () => {
  window.history.replaceState({}, '', '/login');
  render(<App />);
  const forgotBtn = await screen.findByRole('button', { name: /forgot password\?/i }, { timeout: 4000 });
  fireEvent.click(forgotBtn);
  expect(await screen.findByRole('status')).toHaveTextContent(/forgot password will be introduced soon/i);
});

test('authenticated user can update name and preferred language on profile page', async () => {
  localStorage.setItem('token', 'valid-token');
  localStorage.setItem('user', JSON.stringify({
    id: 4,
    name: 'Priya',
    email: 'learner@openpath.edu',
    role: 'LEARNER',
    preferredLanguage: 'en',
  }));
  api.put.mockResolvedValueOnce({
    data: {
      id: 4,
      name: 'Priya Sharma',
      email: 'learner@openpath.edu',
      role: 'LEARNER',
      preferredLanguage: 'te',
    },
  });

  window.history.replaceState({}, '', '/profile');
  render(<App />);

  fireEvent.change(await screen.findByLabelText(/full name/i, {}, { timeout: 4000 }), {
    target: { value: 'Priya Sharma' },
  });
  fireEvent.change(screen.getByLabelText(/preferred language/i), {
    target: { value: 'te' },
  });
  fireEvent.click(screen.getByRole('button', { name: /save changes/i }));

  expect(await screen.findByRole('status')).toHaveTextContent(/profile updated successfully/i);
  const stored = JSON.parse(localStorage.getItem('user'));
  expect(stored.name).toBe('Priya Sharma');
  expect(stored.preferredLanguage).toBe('te');
});

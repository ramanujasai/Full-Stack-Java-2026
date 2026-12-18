const ROLE_PRIORITY = ['ADMIN', 'REVIEWER', 'CONTRIBUTOR', 'LEARNER'];
const LAST_ROLES_KEY = 'openpath_last_roles';
const ROLE_NOTICE_KEY = 'openpath_role_updated_notice';

export const ROLE_LABELS = {
  LEARNER: 'Learner',
  CONTRIBUTOR: 'Contributor',
  REVIEWER: 'Reviewer',
  ADMIN: 'Admin',
};

export function getStoredUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null');
  } catch {
    localStorage.removeItem('user');
    return null;
  }
}

export function getUserRoles(user = getStoredUser()) {
  if (!user) return [];
  const raw = [];
  if (typeof user.role === 'string' && user.role.trim()) {
    raw.push(...user.role.split(','));
  }
  if (Array.isArray(user.roles)) {
    raw.push(...user.roles);
  }
  const normalized = [];
  raw.forEach((entry) => {
    const clean = String(entry || '').trim().replace(/^ROLE_/, '').toUpperCase();
    if (clean && !normalized.includes(clean)) {
      normalized.push(clean);
    }
  });
  return normalized.sort((a, b) => {
    const idxA = ROLE_PRIORITY.indexOf(a);
    const idxB = ROLE_PRIORITY.indexOf(b);
    return (idxA === -1 ? 99 : idxA) - (idxB === -1 ? 99 : idxB);
  });
}

export function hasRole(role, user = getStoredUser()) {
  if (!role) return false;
  const target = String(role).trim().replace(/^ROLE_/, '').toUpperCase();
  return getUserRoles(user).includes(target);
}

export function useRoles(user = getStoredUser()) {
  const userRoles = getUserRoles(user);
  return {
    userRoles,
    hasRole: (role) => {
      if (!role) return false;
      const target = String(role).trim().replace(/^ROLE_/, '').toUpperCase();
      return userRoles.includes(target);
    },
  };
}

export function hasAnyRole(user, allowedRoles) {
  if (!allowedRoles || allowedRoles.length === 0) return true;
  return allowedRoles.some((role) => hasRole(role, user));
}

export function getActiveRole(user = getStoredUser()) {
  const roles = getUserRoles(user);
  if (roles.length === 0) return '';
  const stored = String(localStorage.getItem('activeRole') || '').toUpperCase();
  if (stored && roles.includes(stored)) {
    return stored;
  }
  return roles[0];
}

export function setActiveRole(role) {
  if (role) {
    localStorage.setItem('activeRole', String(role).toUpperCase());
  } else {
    localStorage.removeItem('activeRole');
  }
}

function readRoleHistory() {
  try {
    return JSON.parse(localStorage.getItem(LAST_ROLES_KEY) || '{}') || {};
  } catch {
    return {};
  }
}

export function consumeRoleUpdateNotice() {
  const msg = sessionStorage.getItem(ROLE_NOTICE_KEY) || '';
  if (msg) {
    sessionStorage.removeItem(ROLE_NOTICE_KEY);
  }
  return msg;
}

export function persistAuthSession(userData, options = {}) {
  if (!userData) return null;
  const roleString = typeof userData.role === 'string' && userData.role.trim()
    ? userData.role
    : Array.isArray(userData.roles)
      ? userData.roles.join(',')
      : 'LEARNER';
  const normalizedUser = {
    ...userData,
    role: roleString,
    roles: roleString.split(',').map((r) => r.trim().toUpperCase()).filter(Boolean),
  };

  if (options.checkRoleChange) {
    const emailKey = String(normalizedUser.email || '').trim().toLowerCase();
    const existingStored = getStoredUser();
    const history = readRoleHistory();
    const previousRoleStr =
      existingStored && String(existingStored.email || '').toLowerCase() === emailKey
        ? existingStored.role
        : history[emailKey];

    if (previousRoleStr) {
      const prevSet = getUserRoles({ role: previousRoleStr }).join(',');
      const nextSet = getUserRoles(normalizedUser).join(',');
      if (prevSet !== nextSet) {
        sessionStorage.setItem(ROLE_NOTICE_KEY, 'Your roles were updated');
      }
    }
    if (emailKey) {
      history[emailKey] = roleString;
      localStorage.setItem(LAST_ROLES_KEY, JSON.stringify(history));
    }
  } else if (normalizedUser.email) {
    const emailKey = String(normalizedUser.email).trim().toLowerCase();
    const history = readRoleHistory();
    history[emailKey] = roleString;
    localStorage.setItem(LAST_ROLES_KEY, JSON.stringify(history));
  }

  if (userData.token) {
    localStorage.setItem('token', userData.token);
  }
  localStorage.setItem('user', JSON.stringify(normalizedUser));
  setActiveRole(getUserRoles(normalizedUser)[0]);
  return normalizedUser;
}

export function clearSession() {
  localStorage.removeItem('token');
  localStorage.removeItem('user');
  localStorage.removeItem('activeRole');
}

export function dashboardPathForRole(roleOrUser) {
  const resolved = typeof roleOrUser === 'object' && roleOrUser !== null
    ? getActiveRole(roleOrUser)
    : String(roleOrUser || '').toUpperCase();
  if (resolved.includes('ADMIN')) return '/admin/users';
  if (resolved.includes('REVIEWER')) return '/reviewer';
  if (resolved.includes('CONTRIBUTOR')) return '/contributor';
  return '/dashboard';
}

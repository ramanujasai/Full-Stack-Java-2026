export function dashboardPathForRole(role) {
  const normalized = String(role || '').toUpperCase();
  if (normalized.includes('ADMIN')) return '/admin/users';
  if (normalized.includes('REVIEWER')) return '/reviewer';
  if (normalized.includes('CONTRIBUTOR')) return '/contributor';
  return '/dashboard';
}

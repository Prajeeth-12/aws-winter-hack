import { useEffect, useState } from 'react';
import { Plus, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { userService } from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';

export function UsersPage() {
  const { user: currentUser } = useAuth();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    role: 'COLLECTION_MANAGER',
    password: '',
  });

  const loadUsers = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await userService.list({ page: 0, size: 50 });
      setUsers(res.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load team directory.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await userService.create(form);
      setCreateOpen(false);
      setForm({ fullName: '', email: '', phone: '', role: 'COLLECTION_MANAGER', password: '' });
      await loadUsers();
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not create user.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggle = async (u) => {
    try {
      await userService.updateStatus(u.id, !u.active);
      await loadUsers();
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update user status.'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-medium text-[#1A1C19]">Team & Roles</h1>
          <p className="mt-1 text-sm text-[#5A5D57]">
            Manage administrators, hub managers, shelter coordinators, and volunteers.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setCreateOpen(true)}
          className="inline-flex items-center gap-2 rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024]"
        >
          <Plus className="h-4 w-4" /> Add Team Member
        </button>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading ? (
        <LoadingState />
      ) : users.length === 0 ? (
        <EmptyState icon={Users} title="No users found" />
      ) : (
        <div className="overflow-hidden rounded-xl border border-[#E2E0D8] bg-white">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-[#EFECE3] bg-[#FAF9F6] text-xs font-semibold tracking-wider text-[#5A5D57] uppercase">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Email</th>
                  <th className="px-4 py-3">Role</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#EFECE3]">
                {users.map((u) => (
                  <tr key={u.id} className="hover:bg-[#FAF9F6]">
                    <td className="px-4 py-3.5 font-semibold text-[#1A1C19]">{u.fullName}</td>
                    <td className="px-4 py-3.5 text-[#5A5D57]">{u.email}</td>
                    <td className="px-4 py-3.5">
                      <StatusBadge value={u.role} />
                    </td>
                    <td className="px-4 py-3.5">
                      <StatusBadge value={u.active ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                    <td className="px-4 py-3.5 text-right">
                      {u.id !== currentUser?.id && (
                        <button
                          type="button"
                          onClick={() => handleToggle(u)}
                          className="text-xs font-semibold text-[#1B4332] hover:underline"
                        >
                          {u.active ? 'Deactivate' : 'Activate'}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create Team Account">
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <label htmlFor="u-name" className="block text-sm font-semibold">Full name</label>
            <input
              id="u-name"
              required
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label htmlFor="u-email" className="block text-sm font-semibold">Email</label>
            <input
              id="u-email"
              type="email"
              required
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="u-phone" className="block text-sm font-semibold">Phone</label>
              <input
                id="u-phone"
                type="tel"
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label htmlFor="u-role" className="block text-sm font-semibold">Role</label>
              <select
                id="u-role"
                value={form.role}
                onChange={(e) => setForm({ ...form, role: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
              >
                <option value="COLLECTION_MANAGER">Collection Manager</option>
                <option value="SHELTER_MANAGER">Shelter Manager</option>
                <option value="DELIVERY_VOLUNTEER">Delivery Volunteer</option>
                <option value="ADMIN">Admin</option>
              </select>
            </div>
          </div>
          <div>
            <label htmlFor="u-pw" className="block text-sm font-semibold">Initial password</label>
            <input
              id="u-pw"
              type="password"
              required
              minLength={8}
              value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setCreateOpen(false)}
              className="rounded-lg border border-[#D3D0C5] px-4 py-2 text-sm font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024]"
            >
              {submitting ? 'Creating...' : 'Create User'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

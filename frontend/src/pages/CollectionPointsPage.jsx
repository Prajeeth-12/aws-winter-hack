import { useEffect, useState } from 'react';
import { MapPin, Plus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { collectionService, userService } from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';
import { OperationsMap } from '../components/OperationsMap';

export function CollectionPointsPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const [hubs, setHubs] = useState([]);
  const [managers, setManagers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    name: '',
    address: '',
    city: '',
    state: '',
    postalCode: '',
    latitude: '47.6080',
    longitude: '-122.3330',
    managerId: '',
    capacityUnits: '500',
  });

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await collectionService.list({ page: 0, size: 50 });
      setHubs(res.content || []);
      if (isAdmin) {
        const mgrRes = await userService.list({ role: 'COLLECTION_MANAGER', page: 0, size: 50 });
        setManagers(mgrRes.content || []);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load collection points.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [isAdmin]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await collectionService.create({
        name: form.name,
        address: form.address,
        city: form.city,
        state: form.state,
        postalCode: form.postalCode,
        latitude: parseFloat(form.latitude),
        longitude: parseFloat(form.longitude),
        managerId: form.managerId || null,
        capacityUnits: parseInt(form.capacityUnits, 10),
      });
      setCreateOpen(false);
      setForm({
        name: '',
        address: '',
        city: '',
        state: '',
        postalCode: '',
        latitude: '47.6080',
        longitude: '-122.3330',
        managerId: '',
        capacityUnits: '500',
      });
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to create collection point.'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleStatus = async (hub) => {
    try {
      await collectionService.updateStatus(hub.id, !hub.active);
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update hub status.'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-medium text-[#1A1C19]">Collection Hubs</h1>
          <p className="mt-1 text-sm text-[#5A5D57]">
            Verified drop-off and storage points indexed with PostGIS coordinates.
          </p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={() => setCreateOpen(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024]"
          >
            <Plus className="h-4 w-4" /> New Collection Hub
          </button>
        )}
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading ? (
        <LoadingState />
      ) : hubs.length === 0 ? (
        <EmptyState
          icon={MapPin}
          title="No collection hubs registered"
          description="Create a collection hub with latitude and longitude coordinates to start receiving donations."
        />
      ) : (
        <>
          <OperationsMap collectionPoints={hubs} heightClass="h-[300px]" />

          <div className="overflow-hidden rounded-xl border border-[#E2E0D8] bg-white">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-[#EFECE3] bg-[#FAF9F6] text-xs font-semibold tracking-wider text-[#5A5D57] uppercase">
                  <tr>
                    <th className="px-4 py-3">Hub</th>
                    <th className="px-4 py-3">Location</th>
                    <th className="px-4 py-3">Manager</th>
                    <th className="px-4 py-3">Capacity</th>
                    <th className="px-4 py-3">Status</th>
                    {isAdmin && <th className="px-4 py-3 text-right">Actions</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#EFECE3]">
                  {hubs.map((hub) => (
                    <tr key={hub.id} className="hover:bg-[#FAF9F6]">
                      <td className="px-4 py-3.5">
                        <p className="font-semibold text-[#1A1C19]">{hub.name}</p>
                        <p className="text-xs text-[#5A5D57]">{hub.address}</p>
                      </td>
                      <td className="px-4 py-3.5">
                        <p className="text-[#1A1C19]">
                          {hub.city}, {hub.state} {hub.postalCode}
                        </p>
                        <p className="font-mono-num text-[11px] text-[#6B6E68]">
                          {hub.latitude.toFixed(4)}, {hub.longitude.toFixed(4)}
                        </p>
                      </td>
                      <td className="px-4 py-3.5 text-[#3F423D]">
                        {hub.managerName || <span className="text-[#8B8E87]">Unassigned</span>}
                      </td>
                      <td className="font-mono-num px-4 py-3.5 font-medium">{hub.capacityUnits}</td>
                      <td className="px-4 py-3.5">
                        <StatusBadge value={hub.active ? 'ACTIVE' : 'INACTIVE'} />
                      </td>
                      {isAdmin && (
                        <td className="px-4 py-3.5 text-right">
                          <button
                            type="button"
                            onClick={() => handleToggleStatus(hub)}
                            className="text-xs font-semibold text-[#1B4332] hover:underline"
                          >
                            {hub.active ? 'Deactivate' : 'Activate'}
                          </button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Register Collection Hub"
        subtitle="Coordinates are automatically indexed in PostGIS for nearest-hub matching."
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <label htmlFor="cp-name" className="block text-sm font-semibold">Hub name</label>
            <input
              id="cp-name"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              placeholder="Central Blanket Hub"
            />
          </div>
          <div>
            <label htmlFor="cp-addr" className="block text-sm font-semibold">Street address</label>
            <input
              id="cp-addr"
              required
              value={form.address}
              onChange={(e) => setForm({ ...form, address: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              placeholder="123 Main Street"
            />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label htmlFor="cp-city" className="block text-sm font-semibold">City</label>
              <input
                id="cp-city"
                required
                value={form.city}
                onChange={(e) => setForm({ ...form, city: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label htmlFor="cp-state" className="block text-sm font-semibold">State</label>
              <input
                id="cp-state"
                required
                value={form.state}
                onChange={(e) => setForm({ ...form, state: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label htmlFor="cp-zip" className="block text-sm font-semibold">Postal code</label>
              <input
                id="cp-zip"
                required
                value={form.postalCode}
                onChange={(e) => setForm({ ...form, postalCode: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="cp-lat" className="block text-sm font-semibold">Latitude</label>
              <input
                id="cp-lat"
                type="number"
                step="any"
                required
                value={form.latitude}
                onChange={(e) => setForm({ ...form, latitude: e.target.value })}
                className="font-mono-num mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label htmlFor="cp-lng" className="block text-sm font-semibold">Longitude</label>
              <input
                id="cp-lng"
                type="number"
                step="any"
                required
                value={form.longitude}
                onChange={(e) => setForm({ ...form, longitude: e.target.value })}
                className="font-mono-num mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="cp-cap" className="block text-sm font-semibold">Capacity (units)</label>
              <input
                id="cp-cap"
                type="number"
                min="1"
                required
                value={form.capacityUnits}
                onChange={(e) => setForm({ ...form, capacityUnits: e.target.value })}
                className="font-mono-num mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label htmlFor="cp-mgr" className="block text-sm font-semibold">Assign manager</label>
              <select
                id="cp-mgr"
                value={form.managerId}
                onChange={(e) => setForm({ ...form, managerId: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
              >
                <option value="">Unassigned</option>
                {managers.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.fullName}
                  </option>
                ))}
              </select>
            </div>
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
              className="rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024] disabled:opacity-60"
            >
              {submitting ? 'Saving...' : 'Create Hub'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

import { useEffect, useState } from 'react';
import { PackagePlus, Plus, Trash2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { collectionService, donationService, inventoryService } from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';

export function DonationsPage() {
  const { user } = useAuth();
  const [hubs, setHubs] = useState([]);
  const [categories, setCategories] = useState([]);
  const [donations, setDonations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const [collectionPointId, setCollectionPointId] = useState('');
  const [donorName, setDonorName] = useState('');
  const [donorPhone, setDonorPhone] = useState('');
  const [notes, setNotes] = useState('');
  const [items, setItems] = useState([
    { categoryId: '', itemName: '', size: '', condition: 'GOOD', quantity: 10 },
  ]);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [hubsRes, catsRes, donRes] = await Promise.all([
        collectionService.list({ activeOnly: true, page: 0, size: 50 }),
        inventoryService.listCategories(),
        donationService.list({ page: 0, size: 20 }),
      ]);
      const hubList = hubsRes.content || [];
      const catList = catsRes || [];
      const availableHubs =
        user?.role === 'ADMIN' ? hubList : hubList.filter((h) => h.managerId === user?.id);
      setHubs(availableHubs);
      setCategories(catList);
      setDonations(donRes.content || []);

      if (availableHubs[0] && !collectionPointId) setCollectionPointId(availableHubs[0].id);
      if (catList[0]) {
        setItems((prev) =>
          prev.map((it) => (it.categoryId ? it : { ...it, categoryId: catList[0].id }))
        );
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load donations workspace.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const addItemRow = () => {
    setItems((prev) => [
      ...prev,
      { categoryId: categories[0]?.id || '', itemName: '', size: '', condition: 'GOOD', quantity: 1 },
    ]);
  };

  const removeItemRow = (idx) => {
    setItems((prev) => prev.filter((_, i) => i !== idx));
  };

  const updateItem = (idx, patch) => {
    setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, ...patch } : it)));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setSuccessMsg('');
    try {
      await donationService.create({
        collectionPointId,
        donorName: donorName || null,
        donorPhone: donorPhone || null,
        notes: notes || null,
        items: items.map((it) => ({
          categoryId: it.categoryId,
          itemName: it.itemName,
          size: it.size || null,
          condition: it.condition,
          quantity: Number(it.quantity),
        })),
      });
      setDonorName('');
      setDonorPhone('');
      setNotes('');
      setItems([{ categoryId: categories[0]?.id || '', itemName: '', size: '', condition: 'GOOD', quantity: 10 }]);
      setSuccessMsg('Donation recorded and inventory ledger updated.');
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not record donation.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingState message="Loading donation intake..." />;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl font-medium text-[#1A1C19]">Record Donations</h1>
        <p className="mt-1 text-sm text-[#5A5D57]">
          Log donor drop-offs at your collection hub. Each verified item immediately updates stock and writes an audit event.
        </p>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />
      {successMsg && (
        <div className="rounded-lg border border-[#A7F3D0] bg-[#ECFDF5] px-4 py-3 text-sm font-medium text-[#065F46]">
          {successMsg}
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        <form
          onSubmit={handleSubmit}
          className="space-y-4 rounded-xl border border-[#E2E0D8] bg-white p-6 lg:col-span-6"
        >
          <h2 className="text-base font-semibold text-[#1A1C19]">New Drop-Off Intake</h2>

          <div>
            <label htmlFor="don-hub" className="block text-sm font-semibold">Collection hub</label>
            <select
              id="don-hub"
              required
              value={collectionPointId}
              onChange={(e) => setCollectionPointId(e.target.value)}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
            >
              {hubs.map((h) => (
                <option key={h.id} value={h.id}>
                  {h.name} ({h.city})
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="don-name" className="block text-sm font-semibold">Donor name</label>
              <input
                id="don-name"
                value={donorName}
                onChange={(e) => setDonorName(e.target.value)}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
                placeholder="Walk-in / Anonymous"
              />
            </div>
            <div>
              <label htmlFor="don-phone" className="block text-sm font-semibold">Donor phone</label>
              <input
                id="don-phone"
                type="tel"
                value={donorPhone}
                onChange={(e) => setDonorPhone(e.target.value)}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
                placeholder="+1 555 0100"
              />
            </div>
          </div>

          <div>
            <label htmlFor="don-notes" className="block text-sm font-semibold">Intake notes</label>
            <input
              id="don-notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              placeholder="Winter drive drop-off"
            />
          </div>

          <div className="space-y-3 border-t border-[#EFECE3] pt-4">
            <div className="flex items-center justify-between">
              <span className="text-sm font-semibold text-[#1A1C19]">Items</span>
              <button
                type="button"
                onClick={addItemRow}
                className="inline-flex items-center gap-1 text-xs font-semibold text-[#1B4332] hover:underline"
              >
                <Plus className="h-3.5 w-3.5" /> Add row
              </button>
            </div>

            {items.map((item, idx) => (
              <div key={idx} className="space-y-2 rounded-lg border border-[#E2E0D8] bg-[#FAF9F6] p-3">
                <div className="grid grid-cols-2 gap-2">
                  <select
                    aria-label="Item category"
                    required
                    value={item.categoryId}
                    onChange={(e) => updateItem(idx, { categoryId: e.target.value })}
                    className="rounded-lg border border-[#D3D0C5] bg-white px-2.5 py-1.5 text-sm"
                  >
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                  <input
                    aria-label="Item description"
                    required
                    value={item.itemName}
                    onChange={(e) => updateItem(idx, { itemName: e.target.value })}
                    className="rounded-lg border border-[#D3D0C5] bg-white px-2.5 py-1.5 text-sm"
                    placeholder="e.g. Heavy Wool Blanket"
                  />
                </div>
                <div className="grid grid-cols-3 gap-2">
                  <select
                    aria-label="Condition"
                    value={item.condition}
                    onChange={(e) => updateItem(idx, { condition: e.target.value })}
                    className="rounded-lg border border-[#D3D0C5] bg-white px-2.5 py-1.5 text-sm"
                  >
                    <option value="GOOD">GOOD</option>
                    <option value="FAIR">FAIR</option>
                    <option value="DAMAGED">DAMAGED</option>
                  </select>
                  <input
                    aria-label="Quantity"
                    type="number"
                    min="1"
                    required
                    value={item.quantity}
                    onChange={(e) => updateItem(idx, { quantity: e.target.value })}
                    className="font-mono-num rounded-lg border border-[#D3D0C5] bg-white px-2.5 py-1.5 text-sm"
                  />
                  <div className="flex items-center gap-1.5">
                    <input
                      aria-label="Size"
                      value={item.size}
                      onChange={(e) => updateItem(idx, { size: e.target.value })}
                      className="w-full rounded-lg border border-[#D3D0C5] bg-white px-2.5 py-1.5 text-sm"
                      placeholder="Size"
                    />
                    {items.length > 1 && (
                      <button
                        type="button"
                        onClick={() => removeItemRow(idx)}
                        aria-label="Remove item row"
                        className="p-1.5 text-[#991B1B] hover:bg-[#FEF2F2] rounded"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>

          <button
            type="submit"
            disabled={submitting || hubs.length === 0}
            className="w-full rounded-lg bg-[#1B4332] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#133024] disabled:opacity-60"
          >
            {submitting ? 'Recording Donation...' : 'Record Donation'}
          </button>
        </form>

        <div className="space-y-4 lg:col-span-6">
          <h2 className="text-base font-semibold text-[#1A1C19]">Recent Drop-Offs</h2>
          {donations.length === 0 ? (
            <EmptyState
              icon={PackagePlus}
              title="No donations logged yet"
              description="Submit the intake form to register your first supply drop-off."
            />
          ) : (
            <div className="space-y-3">
              {donations.map((d) => (
                <div key={d.id} className="rounded-xl border border-[#E2E0D8] bg-white p-4">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="font-semibold text-[#1A1C19]">
                        {d.donorName || 'Anonymous Donor'} → {d.collectionPointName}
                      </p>
                      <p className="font-mono-num text-xs text-[#6B6E68]">
                        {new Date(d.receivedAt).toLocaleString()} · Recorded by {d.recordedByName}
                      </p>
                    </div>
                  </div>
                  <div className="mt-3 flex flex-wrap gap-2">
                    {d.items.map((it) => (
                      <div
                        key={it.id}
                        className="inline-flex items-center gap-2 rounded-lg border border-[#EFECE3] bg-[#FAF9F6] px-2.5 py-1 text-xs"
                      >
                        <span className="font-mono-num font-semibold">{it.quantity}×</span>
                        <span>{it.itemName}</span>
                        <StatusBadge value={it.condition} />
                      </div>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

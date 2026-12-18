import { useEffect, useState } from 'react';
import { AlertTriangle, Boxes, History } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { collectionService, inventoryService } from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';

export function InventoryPage() {
  const { user } = useAuth();
  const canMutate = user?.role === 'ADMIN' || user?.role === 'COLLECTION_MANAGER';

  const [stocks, setStocks] = useState([]);
  const [hubs, setHubs] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [filters, setFilters] = useState({
    collectionPointId: '',
    categoryId: '',
    allocatableOnly: false,
  });

  const [damageTarget, setDamageTarget] = useState(null);
  const [damageQty, setDamageQty] = useState('1');
  const [damageNotes, setDamageNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [ledgerTarget, setLedgerTarget] = useState(null);
  const [events, setEvents] = useState([]);
  const [loadingEvents, setLoadingEvents] = useState(false);

  const loadStocks = async (activeFilters = filters) => {
    setLoading(true);
    setError('');
    try {
      const params = {
        page: 0,
        size: 50,
        allocatableOnly: activeFilters.allocatableOnly,
      };
      if (activeFilters.collectionPointId) params.collectionPointId = activeFilters.collectionPointId;
      if (activeFilters.categoryId) params.categoryId = activeFilters.categoryId;

      const res = await inventoryService.listStocks(params);
      setStocks(res.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load inventory.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    Promise.all([
      collectionService.list({ page: 0, size: 50 }),
      inventoryService.listCategories(),
    ])
      .then(([hubsRes, catsRes]) => {
        setHubs(hubsRes.content || []);
        setCategories(catsRes || []);
      })
      .catch(() => {});
    loadStocks();
  }, []);

  const openLedger = async (stock) => {
    setLedgerTarget(stock);
    setLoadingEvents(true);
    try {
      const res = await inventoryService.listEvents(stock.id, { page: 0, size: 30 });
      setEvents(res.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load audit events.'));
    } finally {
      setLoadingEvents(false);
    }
  };

  const handleMarkDamaged = async (e) => {
    e.preventDefault();
    if (!damageTarget) return;
    setSubmitting(true);
    setError('');
    try {
      await inventoryService.markDamaged(damageTarget.id, {
        quantity: parseInt(damageQty, 10),
        notes: damageNotes || null,
      });
      setDamageTarget(null);
      setDamageQty('1');
      setDamageNotes('');
      await loadStocks();
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not mark items damaged.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-3xl font-medium text-[#1A1C19]">Inventory & Audit Ledger</h1>
        <p className="mt-1 text-sm text-[#5A5D57]">
          Live stock counts per hub, condition, and append-only event history. Damaged items are never allocatable.
        </p>
      </div>

      {/* Filters */}
      <div className="flex flex-wrap items-center gap-3 rounded-xl border border-[#E2E0D8] bg-white p-4">
        <select
          aria-label="Filter by collection hub"
          value={filters.collectionPointId}
          onChange={(e) => {
            const next = { ...filters, collectionPointId: e.target.value };
            setFilters(next);
            loadStocks(next);
          }}
          className="rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
        >
          <option value="">All Collection Hubs</option>
          {hubs.map((h) => (
            <option key={h.id} value={h.id}>
              {h.name}
            </option>
          ))}
        </select>

        <select
          aria-label="Filter by category"
          value={filters.categoryId}
          onChange={(e) => {
            const next = { ...filters, categoryId: e.target.value };
            setFilters(next);
            loadStocks(next);
          }}
          className="rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
        >
          <option value="">All Categories</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>

        <label className="inline-flex cursor-pointer items-center gap-2 text-sm font-medium text-[#1A1C19]">
          <input
            type="checkbox"
            checked={filters.allocatableOnly}
            onChange={(e) => {
              const next = { ...filters, allocatableOnly: e.target.checked };
              setFilters(next);
              loadStocks(next);
            }}
            className="h-4 w-4 rounded border-[#D3D0C5] accent-[#1B4332]"
          />
          Allocatable stock only
        </label>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading ? (
        <LoadingState />
      ) : stocks.length === 0 ? (
        <EmptyState
          icon={Boxes}
          title="No matching inventory"
          description="Record a donation or adjust your filters to view stock balances."
        />
      ) : (
        <div className="overflow-hidden rounded-xl border border-[#E2E0D8] bg-white">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-[#EFECE3] bg-[#FAF9F6] text-xs font-semibold tracking-wider text-[#5A5D57] uppercase">
                <tr>
                  <th className="px-4 py-3">Hub</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Condition</th>
                  <th className="px-4 py-3 text-right">Total</th>
                  <th className="px-4 py-3 text-right">Reserved</th>
                  <th className="px-4 py-3 text-right">Available</th>
                  {canMutate && <th className="px-4 py-3 text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-[#EFECE3]">
                {stocks.map((s) => (
                  <tr key={s.id} className="hover:bg-[#FAF9F6]">
                    <td className="px-4 py-3.5 font-semibold text-[#1A1C19]">{s.collectionPointName}</td>
                    <td className="px-4 py-3.5">{s.categoryName}</td>
                    <td className="px-4 py-3.5">
                      <StatusBadge value={s.condition} />
                    </td>
                    <td className="font-mono-num px-4 py-3.5 text-right">{s.totalQuantity}</td>
                    <td className="font-mono-num px-4 py-3.5 text-right text-[#92400E]">{s.reservedQuantity}</td>
                    <td className="font-mono-num px-4 py-3.5 text-right font-semibold text-[#1B4332]">
                      {s.availableQuantity}
                    </td>
                    {canMutate && (
                      <td className="px-4 py-3.5 text-right">
                        <div className="inline-flex items-center gap-3">
                          <button
                            type="button"
                            onClick={() => openLedger(s)}
                            className="inline-flex items-center gap-1 text-xs font-semibold text-[#1B4332] hover:underline"
                          >
                            <History className="h-3.5 w-3.5" /> Ledger
                          </button>
                          {s.condition !== 'DAMAGED' && s.availableQuantity > 0 && (
                            <button
                              type="button"
                              onClick={() => {
                                setDamageTarget(s);
                                setDamageQty('1');
                              }}
                              className="inline-flex items-center gap-1 text-xs font-semibold text-[#C2410C] hover:underline"
                            >
                              <AlertTriangle className="h-3.5 w-3.5" /> Mark Damaged
                            </button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Mark Damaged Modal */}
      <Modal
        open={Boolean(damageTarget)}
        onClose={() => setDamageTarget(null)}
        title="Flag Damaged Stock"
        subtitle={
          damageTarget
            ? `${damageTarget.collectionPointName} · ${damageTarget.categoryName} (Available: ${damageTarget.availableQuantity})`
            : ''
        }
      >
        <form onSubmit={handleMarkDamaged} className="space-y-4">
          <div>
            <label htmlFor="dmg-qty" className="block text-sm font-semibold">Quantity damaged</label>
            <input
              id="dmg-qty"
              type="number"
              min="1"
              max={damageTarget?.availableQuantity || 1}
              required
              value={damageQty}
              onChange={(e) => setDamageQty(e.target.value)}
              className="font-mono-num mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label htmlFor="dmg-notes" className="block text-sm font-semibold">Reason / notes</label>
            <input
              id="dmg-notes"
              value={damageNotes}
              onChange={(e) => setDamageNotes(e.target.value)}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              placeholder="Water stain during inspection"
            />
          </div>
          <div className="flex justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={() => setDamageTarget(null)}
              className="rounded-lg border border-[#D3D0C5] px-4 py-2 text-sm font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-lg bg-[#C2410C] px-4 py-2 text-sm font-semibold text-white hover:bg-[#9A3412] disabled:opacity-60"
            >
              {submitting ? 'Updating...' : 'Confirm Damaged'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Audit Ledger Modal */}
      <Modal
        open={Boolean(ledgerTarget)}
        onClose={() => setLedgerTarget(null)}
        title="Inventory Audit Ledger"
        subtitle={
          ledgerTarget ? `${ledgerTarget.collectionPointName} · ${ledgerTarget.categoryName} (${ledgerTarget.condition})` : ''
        }
        maxWidth="max-w-2xl"
      >
        {loadingEvents ? (
          <LoadingState message="Loading audit trail..." />
        ) : events.length === 0 ? (
          <p className="text-sm text-[#5A5D57]">No events recorded yet.</p>
        ) : (
          <div className="divide-y divide-[#EFECE3]">
            {events.map((ev) => (
              <div key={ev.id} className="flex items-start justify-between gap-4 py-3 text-sm">
                <div>
                  <div className="flex items-center gap-2">
                    <StatusBadge value={ev.eventType} />
                    <span className="font-mono-num text-xs font-semibold text-[#1A1C19]">
                      {ev.quantityDelta > 0 ? `+${ev.quantityDelta}` : ev.quantityDelta}
                    </span>
                  </div>
                  {ev.notes && <p className="mt-1 text-xs text-[#5A5D57]">{ev.notes}</p>}
                  <p className="font-mono-num mt-1 text-[11px] text-[#6B6E68]">
                    {new Date(ev.createdAt).toLocaleString()} · {ev.performedByName}
                  </p>
                </div>
                <div className="font-mono-num text-right text-xs text-[#5A5D57]">
                  <div>Total: {ev.resultingTotal}</div>
                  <div>Avail: {ev.resultingAvailable}</div>
                </div>
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}

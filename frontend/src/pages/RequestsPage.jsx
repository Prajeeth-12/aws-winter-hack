import { useEffect, useState } from 'react';
import { ClipboardList, Compass, Plus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import {
  allocationService,
  inventoryService,
  matchingService,
  requestService,
  shelterService,
} from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';

export function RequestsPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';

  const [requests, setRequests] = useState([]);
  const [shelters, setShelters] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [createOpen, setCreateOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form, setForm] = useState({
    shelterId: '',
    categoryId: '',
    requestedQuantity: '20',
    priority: 'HIGH',
    notes: '',
  });

  const [matchTarget, setMatchTarget] = useState(null);
  const [maxDistanceKm, setMaxDistanceKm] = useState('50');
  const [matchPlan, setMatchPlan] = useState(null);
  const [loadingMatch, setLoadingMatch] = useState(false);
  const [allocating, setAllocating] = useState(false);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [reqRes, shRes, catRes] = await Promise.all([
        requestService.list({ page: 0, size: 50 }),
        shelterService.list({ activeOnly: true, page: 0, size: 50 }),
        inventoryService.listCategories(),
      ]);
      const shList = shRes.content || [];
      const catList = catRes || [];
      setRequests(reqRes.content || []);
      setShelters(shList);
      setCategories(catList);

      const myShelter = shList.find((s) => s.managerId === user?.id) || shList[0];
      setForm((prev) => ({
        ...prev,
        shelterId: prev.shelterId || myShelter?.id || '',
        categoryId: prev.categoryId || catList[0]?.id || '',
      }));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load shelter requests.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await requestService.create({
        shelterId: form.shelterId,
        categoryId: form.categoryId,
        requestedQuantity: parseInt(form.requestedQuantity, 10),
        priority: form.priority,
        notes: form.notes || null,
      });
      setCreateOpen(false);
      setForm((prev) => ({ ...prev, notes: '' }));
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to submit supply request.'));
    } finally {
      setSubmitting(false);
    }
  };

  const openMatching = async (req, dist = maxDistanceKm) => {
    setMatchTarget(req);
    setLoadingMatch(true);
    setError('');
    try {
      const plan = await matchingService.findCandidates(req.id, Number(dist));
      setMatchPlan(plan);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to run PostGIS matching.'));
      setMatchPlan(null);
    } finally {
      setLoadingMatch(false);
    }
  };

  const handleAutoAllocate = async () => {
    if (!matchTarget) return;
    setAllocating(true);
    setError('');
    try {
      await allocationService.autoAllocate(matchTarget.id, Number(maxDistanceKm));
      setMatchTarget(null);
      setMatchPlan(null);
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Auto-allocation failed.'));
    } finally {
      setAllocating(false);
    }
  };

  const handleCancelRequest = async (id) => {
    try {
      await requestService.cancel(id);
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not cancel request.'));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-medium text-[#1A1C19]">Supply Requests</h1>
          <p className="mt-1 text-sm text-[#5A5D57]">
            Shelter requirements matched deterministically against nearest collection hubs via PostGIS.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setCreateOpen(true)}
          disabled={shelters.length === 0}
          className="inline-flex items-center gap-2 rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024] disabled:opacity-50"
        >
          <Plus className="h-4 w-4" /> New Request
        </button>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading ? (
        <LoadingState />
      ) : requests.length === 0 ? (
        <EmptyState
          icon={ClipboardList}
          title="No supply requests yet"
          description="Submit a shelter supply requirement to start matching and allocating stock."
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {requests.map((r) => {
            const pct = Math.min(100, Math.round((r.allocatedQuantity / r.requestedQuantity) * 100));
            const canMatch = r.status === 'OPEN' || r.status === 'PARTIALLY_ALLOCATED';
            return (
              <div key={r.id} className="rounded-xl border border-[#E2E0D8] bg-white p-5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <StatusBadge value={r.priority} />
                      <StatusBadge value={r.status} />
                    </div>
                    <h3 className="mt-2.5 text-base font-semibold text-[#1A1C19]">
                      {r.requestedQuantity} × {r.categoryName}
                    </h3>
                    <p className="text-sm text-[#5A5D57]">{r.shelterName}</p>
                  </div>
                  <div className="font-mono-num text-right text-xs text-[#5A5D57]">
                    <div>
                      {r.allocatedQuantity} / {r.requestedQuantity}
                    </div>
                    <div>allocated</div>
                  </div>
                </div>

                <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-[#EFECE3]">
                  <div
                    className="h-full rounded-full bg-[#1B4332] transition-all"
                    style={{ width: `${pct}%` }}
                  />
                </div>

                {r.notes && <p className="mt-3 text-xs text-[#5A5D57]">{r.notes}</p>}

                <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-[#EFECE3] pt-3">
                  <span className="font-mono-num text-[11px] text-[#6B6E68]">
                    {new Date(r.createdAt).toLocaleDateString()}
                  </span>
                  <div className="flex items-center gap-2">
                    {canMatch && (
                      <button
                        type="button"
                        onClick={() => openMatching(r)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-[#1B4332] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#133024]"
                      >
                        <Compass className="h-3.5 w-3.5" />
                        {isAdmin ? 'Match & Allocate' : 'Preview Match'}
                      </button>
                    )}
                    {r.status === 'OPEN' && r.allocatedQuantity === 0 && (
                      <button
                        type="button"
                        onClick={() => handleCancelRequest(r.id)}
                        className="rounded-lg border border-[#D3D0C5] px-3 py-1.5 text-xs font-semibold text-[#5A5D57] hover:text-[#991B1B]"
                      >
                        Cancel
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* New Request Modal */}
      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Submit Supply Request">
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <label htmlFor="req-shelter" className="block text-sm font-semibold">Shelter</label>
            <select
              id="req-shelter"
              required
              value={form.shelterId}
              onChange={(e) => setForm({ ...form, shelterId: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
            >
              {shelters.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name} ({s.city})
                </option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="req-cat" className="block text-sm font-semibold">Category</label>
              <select
                id="req-cat"
                required
                value={form.categoryId}
                onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
                className="mt-1 w-full rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
              >
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label htmlFor="req-qty" className="block text-sm font-semibold">Quantity</label>
              <input
                id="req-qty"
                type="number"
                min="1"
                required
                value={form.requestedQuantity}
                onChange={(e) => setForm({ ...form, requestedQuantity: e.target.value })}
                className="font-mono-num mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label htmlFor="req-pri" className="block text-sm font-semibold">Priority</label>
            <select
              id="req-pri"
              value={form.priority}
              onChange={(e) => setForm({ ...form, priority: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] bg-white px-3 py-2 text-sm"
            >
              <option value="URGENT">URGENT</option>
              <option value="HIGH">HIGH</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="LOW">LOW</option>
            </select>
          </div>
          <div>
            <label htmlFor="req-notes" className="block text-sm font-semibold">Notes</label>
            <input
              id="req-notes"
              value={form.notes}
              onChange={(e) => setForm({ ...form, notes: e.target.value })}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              placeholder="Cold wave incoming tonight"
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
              className="rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024] disabled:opacity-60"
            >
              {submitting ? 'Submitting...' : 'Submit Request'}
            </button>
          </div>
        </form>
      </Modal>

      {/* PostGIS Match & Allocate Modal */}
      <Modal
        open={Boolean(matchTarget)}
        onClose={() => {
          setMatchTarget(null);
          setMatchPlan(null);
        }}
        title="PostGIS Matching Plan"
        subtitle={
          matchTarget
            ? `${matchTarget.shelterName} · Needs ${matchTarget.remainingQuantity} × ${matchTarget.categoryName}`
            : ''
        }
        maxWidth="max-w-2xl"
      >
        <div className="space-y-4">
          <div className="flex items-end gap-3">
            <div>
              <label htmlFor="match-dist" className="block text-xs font-semibold text-[#5A5D57] uppercase">
                Search Radius (km)
              </label>
              <input
                id="match-dist"
                type="number"
                min="1"
                value={maxDistanceKm}
                onChange={(e) => setMaxDistanceKm(e.target.value)}
                className="font-mono-num mt-1 w-32 rounded-lg border border-[#D3D0C5] px-3 py-1.5 text-sm"
              />
            </div>
            <button
              type="button"
              onClick={() => openMatching(matchTarget, maxDistanceKm)}
              className="rounded-lg border border-[#D3D0C5] px-3 py-1.5 text-sm font-semibold hover:border-[#1B4332]"
            >
              Recompute
            </button>
          </div>

          {loadingMatch ? (
            <LoadingState message="Querying PostGIS candidates..." />
          ) : matchPlan ? (
            <>
              <div className="rounded-lg border border-[#E2E0D8] bg-[#FAF9F6] p-3 text-sm">
                <span className="font-semibold">
                  {matchPlan.fullySatisfiable
                    ? 'Full fulfillment available'
                    : `Partial fulfillment (${matchPlan.totalSuggestedQuantity} of ${matchPlan.remainingQuantity})`}
                </span>
              </div>

              {matchPlan.candidates.length === 0 ? (
                <p className="text-sm text-[#5A5D57]">
                  No allocatable stock found within {maxDistanceKm} km.
                </p>
              ) : (
                <div className="divide-y divide-[#EFECE3] rounded-xl border border-[#E2E0D8]">
                  {matchPlan.candidates.map((c) => (
                    <div key={c.inventoryStockId} className="flex items-center justify-between gap-4 p-3.5 text-sm">
                      <div>
                        <p className="font-semibold text-[#1A1C19]">{c.collectionPointName}</p>
                        <p className="font-mono-num text-xs text-[#5A5D57]">
                          {c.distanceKm.toFixed(2)} km · Available: {c.availableQuantity} · {c.condition}
                        </p>
                      </div>
                      <div className="font-mono-num rounded-lg bg-[#ECFDF5] px-3 py-1 text-xs font-semibold text-[#065F46]">
                        Suggest: {c.suggestedQuantity}
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {isAdmin && matchPlan.totalSuggestedQuantity > 0 && (
                <div className="flex justify-end gap-3 pt-2">
                  <button
                    type="button"
                    onClick={handleAutoAllocate}
                    disabled={allocating}
                    className="rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024] disabled:opacity-60"
                  >
                    {allocating ? 'Reserving Stock...' : 'Execute Auto-Allocation & Create Deliveries'}
                  </button>
                </div>
              )}
            </>
          ) : null}
        </div>
      </Modal>
    </div>
  );
}

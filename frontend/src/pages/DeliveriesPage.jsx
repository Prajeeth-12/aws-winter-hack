import { useEffect, useState } from 'react';
import { CheckCircle2, Navigation, PackageCheck, Truck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { deliveryService } from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { Modal } from '../components/Modal';

export function DeliveriesPage() {
  const { user } = useAuth();
  const isVolunteer = user?.role === 'DELIVERY_VOLUNTEER';
  const canConfirm = user?.role === 'ADMIN' || user?.role === 'SHELTER_MANAGER';

  const [tab, setTab] = useState(() => (isVolunteer ? 'available' : 'all'));
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const [confirmTarget, setConfirmTarget] = useState(null);
  const [confirmNotes, setConfirmNotes] = useState('');

  const loadTasks = async (activeTab = tab) => {
    setLoading(true);
    setError('');
    try {
      const params = { page: 0, size: 50 };
      if (activeTab === 'available') params.status = 'AVAILABLE';
      if (activeTab === 'mine') params.myTasks = true;
      const res = await deliveryService.list(params);
      setTasks(res.content || []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load deliveries.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTasks(tab);
  }, [tab]);

  const runAction = async (taskId, actionFn) => {
    setBusyId(taskId);
    setError('');
    try {
      await actionFn(taskId);
      await loadTasks(tab);
    } catch (err) {
      setError(extractErrorMessage(err, 'Action could not be completed.'));
    } finally {
      setBusyId(null);
    }
  };

  const handleConfirm = async (e) => {
    e.preventDefault();
    if (!confirmTarget) return;
    setBusyId(confirmTarget.id);
    setError('');
    try {
      await deliveryService.confirm(confirmTarget.id, confirmNotes || null);
      setConfirmTarget(null);
      setConfirmNotes('');
      await loadTasks(tab);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not confirm delivery.'));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-medium text-[#1A1C19]">Delivery Dispatch</h1>
          <p className="mt-1 text-sm text-[#5A5D57]">
            Atomic volunteer claiming, chain-of-custody tracking, and shelter confirmation.
          </p>
        </div>

        <div className="inline-flex rounded-lg border border-[#E2E0D8] bg-white p-1 text-xs font-semibold">
          <button
            type="button"
            onClick={() => setTab('available')}
            className={`rounded-md px-3 py-1.5 transition ${
              tab === 'available' ? 'bg-[#1B4332] text-white' : 'text-[#5A5D57] hover:text-[#1A1C19]'
            }`}
          >
            Available Runs
          </button>
          {isVolunteer && (
            <button
              type="button"
              onClick={() => setTab('mine')}
              className={`rounded-md px-3 py-1.5 transition ${
                tab === 'mine' ? 'bg-[#1B4332] text-white' : 'text-[#5A5D57] hover:text-[#1A1C19]'
              }`}
            >
              My Runs
            </button>
          )}
          <button
            type="button"
            onClick={() => setTab('all')}
            className={`rounded-md px-3 py-1.5 transition ${
              tab === 'all' ? 'bg-[#1B4332] text-white' : 'text-[#5A5D57] hover:text-[#1A1C19]'
            }`}
          >
            All Deliveries
          </button>
        </div>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {loading ? (
        <LoadingState />
      ) : tasks.length === 0 ? (
        <EmptyState
          icon={Truck}
          title="No delivery runs in this view"
          description="Available delivery tasks appear automatically once an allocation is created."
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {tasks.map((t) => {
            const isMine = t.volunteerId === user?.id;
            const busy = busyId === t.id;
            return (
              <div key={t.id} className="rounded-xl border border-[#E2E0D8] bg-white p-5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <StatusBadge value={t.status} />
                    <h3 className="mt-2.5 text-base font-semibold text-[#1A1C19]">
                      {t.quantity} × {t.categoryCode}
                    </h3>
                    <p className="font-mono-num text-xs text-[#5A5D57]">
                      Route distance: {t.distanceKm.toFixed(2)} km
                    </p>
                  </div>
                  {t.volunteerName && (
                    <span className="rounded-md bg-[#F6F5F1] px-2.5 py-1 text-xs font-medium text-[#1A1C19]">
                      Volunteer: {t.volunteerName}
                    </span>
                  )}
                </div>

                <div className="mt-4 grid gap-2 rounded-lg border border-[#EFECE3] bg-[#FAF9F6] p-3 text-xs">
                  <div>
                    <span className="font-semibold text-[#1B4332] uppercase">Pickup: </span>
                    <span className="font-medium text-[#1A1C19]">{t.collectionPointName}</span> — {t.collectionPointAddress}
                  </div>
                  <div>
                    <span className="font-semibold text-[#C2410C] uppercase">Drop-off: </span>
                    <span className="font-medium text-[#1A1C19]">{t.shelterName}</span> — {t.shelterAddress}
                  </div>
                </div>

                <div className="mt-4 flex flex-wrap justify-end gap-2 border-t border-[#EFECE3] pt-3">
                  {isVolunteer && t.status === 'AVAILABLE' && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => runAction(t.id, deliveryService.claim)}
                      className="rounded-lg bg-[#1B4332] px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-[#133024] disabled:opacity-60"
                    >
                      {busy ? 'Claiming...' : 'Claim Run'}
                    </button>
                  )}

                  {isVolunteer && isMine && t.status === 'CLAIMED' && (
                    <>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => runAction(t.id, deliveryService.unclaim)}
                        className="rounded-lg border border-[#D3D0C5] px-3 py-1.5 text-xs font-semibold text-[#5A5D57] hover:text-[#1A1C19]"
                      >
                        Release Run
                      </button>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => runAction(t.id, deliveryService.pickup)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-[#1B4332] px-3.5 py-1.5 text-xs font-semibold text-white"
                      >
                        <PackageCheck className="h-3.5 w-3.5" /> Mark Picked Up
                      </button>
                    </>
                  )}

                  {isVolunteer && isMine && t.status === 'PICKED_UP' && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => runAction(t.id, deliveryService.inTransit)}
                      className="inline-flex items-center gap-1.5 rounded-lg bg-[#C2410C] px-3.5 py-1.5 text-xs font-semibold text-white"
                    >
                      <Navigation className="h-3.5 w-3.5" /> Start Transit
                    </button>
                  )}

                  {isVolunteer && isMine && t.status === 'IN_TRANSIT' && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => runAction(t.id, deliveryService.deliver)}
                      className="inline-flex items-center gap-1.5 rounded-lg bg-[#1B4332] px-3.5 py-1.5 text-xs font-semibold text-white"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" /> Mark Delivered
                    </button>
                  )}

                  {canConfirm && t.status === 'DELIVERED' && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => setConfirmTarget(t)}
                      className="inline-flex items-center gap-1.5 rounded-lg bg-[#1B4332] px-3.5 py-1.5 text-xs font-semibold text-white"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" /> Confirm Receipt
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      <Modal
        open={Boolean(confirmTarget)}
        onClose={() => setConfirmTarget(null)}
        title="Confirm Shelter Delivery"
        subtitle={
          confirmTarget ? `${confirmTarget.quantity} × ${confirmTarget.categoryCode} from ${confirmTarget.collectionPointName}` : ''
        }
      >
        <form onSubmit={handleConfirm} className="space-y-4">
          <div>
            <label htmlFor="conf-notes" className="block text-sm font-semibold">Confirmation notes</label>
            <textarea
              id="conf-notes"
              rows={3}
              value={confirmNotes}
              onChange={(e) => setConfirmNotes(e.target.value)}
              className="mt-1 w-full rounded-lg border border-[#D3D0C5] px-3 py-2 text-sm"
              placeholder="Verified item count and condition on arrival."
            />
          </div>
          <div className="flex justify-end gap-3">
            <button
              type="button"
              onClick={() => setConfirmTarget(null)}
              className="rounded-lg border border-[#D3D0C5] px-4 py-2 text-sm font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={busyId === confirmTarget?.id}
              className="rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024]"
            >
              Confirm Delivery
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import {
  adminService,
  collectionService,
  deliveryService,
  requestService,
  shelterService,
} from '../services/domainServices';
import { extractErrorMessage } from '../services/apiClient';
import { ErrorBanner, LoadingState, StatCard } from '../components/StateViews';
import { OperationsMap } from '../components/OperationsMap';

export function DashboardPage() {
  const { user } = useAuth();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [overview, setOverview] = useState(null);
  const [hubs, setHubs] = useState([]);
  const [shelters, setShelters] = useState([]);
  const [openRequestsCount, setOpenRequestsCount] = useState(0);
  const [availableDeliveriesCount, setAvailableDeliveriesCount] = useState(0);

  useEffect(() => {
    let active = true;
    const load = async () => {
      setLoading(true);
      setError('');
      try {
        const [hubsRes, sheltersRes] = await Promise.all([
          collectionService.list({ activeOnly: true, page: 0, size: 50 }),
          shelterService.list({ activeOnly: true, page: 0, size: 50 }),
        ]);
        if (!active) return;
        setHubs(hubsRes.content || []);
        setShelters(sheltersRes.content || []);

        if (user?.role === 'ADMIN') {
          const ov = await adminService.getOverview();
          if (active) setOverview(ov);
        } else {
          const [reqRes, delRes] = await Promise.all([
            requestService.list({ status: 'OPEN', page: 0, size: 1 }),
            deliveryService.list({ status: 'AVAILABLE', page: 0, size: 1 }),
          ]);
          if (active) {
            setOpenRequestsCount(reqRes.totalElements || 0);
            setAvailableDeliveriesCount(delRes.totalElements || 0);
          }
        }
      } catch (err) {
        if (active) setError(extractErrorMessage(err, 'Failed to load dashboard overview.'));
      } finally {
        if (active) setLoading(false);
      }
    };
    load();
    return () => {
      active = false;
    };
  }, [user?.role]);

  if (loading) return <LoadingState message="Loading operations overview..." />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-semibold tracking-widest text-[#1B4332] uppercase">
            {user?.role?.replaceAll('_', ' ')} Workspace
          </p>
          <h1 className="font-display mt-1 text-3xl font-medium text-[#1A1C19] sm:text-4xl">
            Operations Overview
          </h1>
        </div>
        <div className="flex flex-wrap gap-2.5">
          {(user?.role === 'ADMIN' || user?.role === 'COLLECTION_MANAGER') && (
            <Link
              to="/donations"
              className="inline-flex items-center gap-2 rounded-lg bg-[#1B4332] px-4 py-2 text-sm font-semibold text-white hover:bg-[#133024]"
            >
              Record Donation <ArrowRight className="h-4 w-4" />
            </Link>
          )}
          {(user?.role === 'ADMIN' || user?.role === 'SHELTER_MANAGER') && (
            <Link
              to="/requests"
              className="inline-flex items-center gap-2 rounded-lg border border-[#D3D0C5] bg-white px-4 py-2 text-sm font-semibold text-[#1A1C19] hover:border-[#1B4332]"
            >
              Supply Requests <ArrowRight className="h-4 w-4" />
            </Link>
          )}
          {user?.role === 'DELIVERY_VOLUNTEER' && (
            <Link
              to="/deliveries"
              className="inline-flex items-center gap-2 rounded-lg bg-[#C2410C] px-4 py-2 text-sm font-semibold text-white hover:bg-[#9A3412]"
            >
              Browse Available Runs <ArrowRight className="h-4 w-4" />
            </Link>
          )}
        </div>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError('')} />

      {user?.role === 'ADMIN' && overview ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard
            label="Allocatable Units"
            value={overview.totalAllocatableUnits}
            hint="Ready across active hubs"
            accent="pine"
          />
          <StatCard
            label="Open Requests"
            value={overview.openRequests + overview.partiallyAllocatedRequests}
            hint={`${overview.partiallyAllocatedRequests} partially allocated`}
            accent="terracotta"
          />
          <StatCard
            label="Active Deliveries"
            value={overview.availableDeliveries + overview.inTransitDeliveries}
            hint={`${overview.availableDeliveries} awaiting volunteer`}
            accent="amber"
          />
          <StatCard
            label="Confirmed Deliveries"
            value={overview.confirmedDeliveries}
            hint={`${overview.activeCollectionPoints} hubs · ${overview.activeShelters} shelters`}
            accent="pine"
          />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard label="Active Collection Hubs" value={hubs.length} accent="pine" />
          <StatCard label="Partner Shelters" value={shelters.length} accent="terracotta" />
          <StatCard label="Open Supply Requests" value={openRequestsCount} accent="amber" />
          <StatCard label="Unclaimed Deliveries" value={availableDeliveriesCount} accent="pine" />
        </div>
      )}

      <OperationsMap collectionPoints={hubs} shelters={shelters} heightClass="h-[400px]" />
    </div>
  );
}

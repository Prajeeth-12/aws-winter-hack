import { useEffect, useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Bell,
  Boxes,
  Building2,
  ClipboardList,
  LayoutDashboard,
  LogOut,
  MapPin,
  Menu,
  PackagePlus,
  Truck,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { notificationService } from '../services/domainServices';

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Overview', icon: LayoutDashboard, roles: ['ADMIN', 'COLLECTION_MANAGER', 'SHELTER_MANAGER', 'DELIVERY_VOLUNTEER'] },
  { to: '/collection-points', label: 'Collection Hubs', icon: MapPin, roles: ['ADMIN', 'COLLECTION_MANAGER'] },
  { to: '/donations', label: 'Record Donations', icon: PackagePlus, roles: ['ADMIN', 'COLLECTION_MANAGER'] },
  { to: '/inventory', label: 'Inventory & Ledger', icon: Boxes, roles: ['ADMIN', 'COLLECTION_MANAGER', 'SHELTER_MANAGER'] },
  { to: '/shelters', label: 'Shelters', icon: Building2, roles: ['ADMIN', 'SHELTER_MANAGER'] },
  { to: '/requests', label: 'Supply Requests', icon: ClipboardList, roles: ['ADMIN', 'SHELTER_MANAGER'] },
  { to: '/deliveries', label: 'Deliveries', icon: Truck, roles: ['ADMIN', 'COLLECTION_MANAGER', 'SHELTER_MANAGER', 'DELIVERY_VOLUNTEER'] },
  { to: '/users', label: 'Team & Roles', icon: Users, roles: ['ADMIN'] },
];

export function AppShell() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const [mobileOpen, setMobileOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notifications, setNotifications] = useState([]);
  const [loadingNotif, setLoadingNotif] = useState(false);

  const visibleNav = NAV_ITEMS.filter((item) => item.roles.includes(user?.role));

  const fetchUnreadCount = async () => {
    try {
      const data = await notificationService.unreadCount();
      setUnreadCount(data.unreadCount || 0);
    } catch {
      // Ignore background poll error
    }
  };

  useEffect(() => {
    fetchUnreadCount();
    const timer = setInterval(fetchUnreadCount, 30000);
    return () => clearInterval(timer);
  }, []);

  const toggleNotifications = async () => {
    const next = !notifOpen;
    setNotifOpen(next);
    if (next) {
      setLoadingNotif(true);
      try {
        const res = await notificationService.list({ page: 0, size: 12 });
        setNotifications(res.content || []);
      } catch {
        // Ignore
      } finally {
        setLoadingNotif(false);
      }
    }
  };

  const handleMarkRead = async (id) => {
    try {
      await notificationService.markRead(id);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
      setUnreadCount((c) => Math.max(0, c - 1));
    } catch {
      // Ignore
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationService.markAllRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      // Ignore
    }
  };

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const roleLabel = user?.role?.replaceAll('_', ' ') || '';

  return (
    <div className="flex min-h-screen bg-[#F6F5F1] text-[#1A1C19]">
      {/* Mobile Backdrop */}
      {mobileOpen && (
        <div
          className="fixed inset-0 z-30 bg-black/40 lg:hidden"
          onClick={() => setMobileOpen(false)}
          aria-hidden="true"
        />
      )}

      {/* Left Pine Rail */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-64 flex-col bg-[#14261E] text-[#E8ECE9] transition-transform duration-200 lg:static lg:translate-x-0 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex items-center justify-between border-b border-white/10 px-5 py-5">
          <Link to="/dashboard" className="flex items-center gap-3" onClick={() => setMobileOpen(false)}>
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#C2410C] font-display text-lg font-semibold text-white">
              B
            </div>
            <div>
              <div className="font-display text-xl leading-none font-medium tracking-tight text-white">
                Blanket Run
              </div>
              <div className="mt-1 text-[10px] font-semibold tracking-widest text-[#9DB0A5] uppercase">
                Winter Relief Ops
              </div>
            </div>
          </Link>
          <button
            type="button"
            onClick={() => setMobileOpen(false)}
            className="rounded p-1 text-[#9DB0A5] hover:text-white lg:hidden"
            aria-label="Close navigation"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4" aria-label="Main navigation">
          {visibleNav.map((item) => {
            const Icon = item.icon;
            const active = location.pathname === item.to;
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setMobileOpen(false)}
                className={`flex items-center gap-3 rounded-lg px-3.5 py-2.5 text-sm font-medium transition ${
                  active
                    ? 'bg-[#1F3A2E] text-white ring-1 ring-white/15'
                    : 'text-[#B8C7BE] hover:bg-white/5 hover:text-white'
                }`}
              >
                <Icon className={`h-4 w-4 ${active ? 'text-[#FDBA74]' : 'text-[#8FA498]'}`} aria-hidden="true" />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="border-t border-white/10 p-4">
          <div className="rounded-lg bg-white/5 px-3 py-2.5">
            <p className="truncate text-sm font-semibold text-white">{user?.fullName}</p>
            <p className="truncate text-[11px] font-medium tracking-wide text-[#9DB0A5] uppercase">{roleLabel}</p>
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className="mt-2 flex w-full items-center justify-center gap-2 rounded-lg border border-white/15 px-3 py-2 text-xs font-semibold text-[#E8ECE9] transition hover:bg-white/10"
          >
            <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
            Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-[#E2E0D8] bg-[#F6F5F1]/90 px-4 backdrop-blur-sm sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="rounded-lg border border-[#E2E0D8] bg-white p-2 text-[#1A1C19] lg:hidden"
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="hidden text-xs font-semibold tracking-wider text-[#5A5D57] uppercase sm:inline">
              Signed in as <strong className="text-[#1A1C19]">{user?.email}</strong>
            </span>
          </div>

          <div className="relative flex items-center gap-3">
            <button
              type="button"
              onClick={toggleNotifications}
              className="relative flex items-center gap-2 rounded-lg border border-[#E2E0D8] bg-white px-3 py-2 text-sm font-medium text-[#1A1C19] transition hover:border-[#1B4332]"
              aria-label="Notifications"
            >
              <Bell className="h-4 w-4 text-[#1B4332]" aria-hidden="true" />
              <span className="hidden sm:inline">Alerts</span>
              {unreadCount > 0 && (
                <span className="font-mono-num inline-flex h-5 min-w-5 items-center justify-center rounded-full bg-[#C2410C] px-1.5 text-[11px] font-bold text-white">
                  {unreadCount}
                </span>
              )}
            </button>

            {notifOpen && (
              <div className="absolute top-12 right-0 z-50 w-80 overflow-hidden rounded-xl border border-[#E2E0D8] bg-white shadow-xl sm:w-96">
                <div className="flex items-center justify-between border-b border-[#EFECE3] px-4 py-3">
                  <span className="text-sm font-semibold text-[#1A1C19]">Notifications</span>
                  {unreadCount > 0 && (
                    <button
                      type="button"
                      onClick={handleMarkAllRead}
                      className="text-xs font-semibold text-[#1B4332] hover:underline"
                    >
                      Mark all read
                    </button>
                  )}
                </div>
                <div className="max-h-80 divide-y divide-[#EFECE3] overflow-y-auto">
                  {loadingNotif ? (
                    <p className="p-4 text-center text-xs text-[#5A5D57]">Loading alerts...</p>
                  ) : notifications.length === 0 ? (
                    <p className="p-6 text-center text-xs text-[#5A5D57]">No notifications yet.</p>
                  ) : (
                    notifications.map((n) => (
                      <div
                        key={n.id}
                        className={`flex items-start justify-between gap-3 p-3.5 ${
                          n.read ? 'bg-white' : 'bg-[#F6F5F1]'
                        }`}
                      >
                        <div>
                          <p className="text-xs font-semibold text-[#1A1C19]">{n.title}</p>
                          <p className="mt-0.5 text-xs text-[#5A5D57]">{n.message}</p>
                          <p className="font-mono-num mt-1 text-[10px] text-[#7A7D76]">
                            {new Date(n.createdAt).toLocaleString()}
                          </p>
                        </div>
                        {!n.read && (
                          <button
                            type="button"
                            onClick={() => handleMarkRead(n.id)}
                            className="shrink-0 text-[11px] font-semibold text-[#1B4332] hover:underline"
                          >
                            Read
                          </button>
                        )}
                      </div>
                    ))
                  )}
                </div>
              </div>
            )}
          </div>
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Network,
  LogOut,
  Menu,
  X,
  LayoutDashboard,
  Layers,
  CreditCard,
  BarChart3,
  MessageSquareWarning,
  Users,
  Radio,
  Receipt,
  MapPin,
  ShieldAlert,
  UserCog,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  end?: boolean;
}

const USER_NAV: NavItem[] = [
  { to: '/', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/plans', label: 'Plan Catalog', icon: Layers },
  { to: '/recharge', label: 'Recharge', icon: CreditCard },
  { to: '/usage', label: 'Usage Analytics', icon: BarChart3 },
  { to: '/complaints', label: 'Complaints', icon: MessageSquareWarning },
];

const STAFF_NAV: NavItem[] = [
  { to: '/staff', label: 'NOC Overview', icon: LayoutDashboard, end: true },
  { to: '/staff/subscribers', label: 'Subscribers', icon: Users },
  { to: '/staff/complaints', label: 'Complaint Queue', icon: Radio },
  { to: '/staff/recharges', label: 'Recharge Log', icon: Receipt },
];

const ADMIN_NAV: NavItem[] = [
  { to: '/admin/plans', label: 'Plans', icon: Layers },
  { to: '/admin/circles', label: 'Circles & Towers', icon: MapPin },
  { to: '/admin/users', label: 'Users & Roles', icon: UserCog },
  { to: '/admin/data-quality', label: 'Data Quality', icon: ShieldAlert },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [drawerOpen, setDrawerOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const sections: { title: string; items: NavItem[] }[] = [];
  if (user?.role === 'USER') {
    sections.push({ title: 'Subscriber', items: USER_NAV });
  }
  if (user?.role === 'STAFF' || user?.role === 'ADMIN') {
    sections.push({ title: 'Operations (NOC)', items: STAFF_NAV });
  }
  if (user?.role === 'ADMIN') {
    sections.push({ title: 'Administration', items: ADMIN_NAV });
  }

  const navContent = (
    <div className="flex flex-col justify-between h-full py-6 px-4">
      <div className="space-y-6">
        {sections.map((section) => (
          <div key={section.title} className="space-y-1.5">
            <div className="px-3 text-[10px] font-mono uppercase tracking-wider text-neutral-400">
              {section.title}
            </div>
            <nav className="space-y-0.5">
              {section.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.end}
                    onClick={() => setDrawerOpen(false)}
                    className={({ isActive }) =>
                      `flex items-center space-x-2.5 px-3 py-2 text-xs font-medium rounded transition-colors duration-150 ${
                        isActive
                          ? 'bg-neutral-900 text-white'
                          : 'text-neutral-600 hover:text-[#0A0A0A] hover:bg-neutral-100'
                      }`
                    }
                  >
                    <Icon className="w-4 h-4" strokeWidth={1.5} />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </nav>
          </div>
        ))}
      </div>

      <div className="pt-4 border-t border-divider space-y-3">
        <div className="px-3">
          <div className="text-xs font-medium text-[#0A0A0A]">{user?.username}</div>
          <div className="font-mono text-[10px] text-neutral-400">ROLE: {user?.role}</div>
        </div>
        <button
          type="button"
          onClick={handleLogout}
          className="w-full flex items-center space-x-2 px-3 py-2 text-xs font-medium text-neutral-600 hover:text-red-700 hover:bg-red-50 rounded transition-colors duration-150"
        >
          <LogOut className="w-4 h-4" strokeWidth={1.5} />
          <span>Sign out</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-[#FAFAFA] text-[#0A0A0A] flex flex-col">
      {/* Top Bar */}
      <header className="bg-white border-b border-divider sticky top-0 z-40 h-14 flex items-center justify-between px-4 lg:px-6">
        <div className="flex items-center space-x-3">
          <button
            type="button"
            onClick={() => setDrawerOpen(!drawerOpen)}
            aria-label="Toggle navigation menu"
            className="lg:hidden p-1.5 text-neutral-600 hover:text-[#0A0A0A]"
          >
            {drawerOpen ? <X className="w-5 h-5" strokeWidth={1.5} /> : <Menu className="w-5 h-5" strokeWidth={1.5} />}
          </button>
          <Link to="/" className="flex items-center space-x-2.5">
            <Network className="w-5 h-5 text-[#0A0A0A]" strokeWidth={1.5} />
            <span className="font-semibold text-sm tracking-tight uppercase">Noida Fibre</span>
          </Link>
        </div>

        <div className="flex items-center space-x-4 text-xs font-mono text-neutral-500">
          <span className="hidden sm:inline">API: /api/v1</span>
          <span className="hidden sm:inline text-neutral-300">/</span>
          <span>{user?.username}</span>
        </div>
      </header>

      <div className="flex-1 flex">
        {/* Desktop Sidebar */}
        <aside className="hidden lg:block w-56 bg-white border-r border-divider shrink-0">
          <div className="sticky top-14 h-[calc(100vh-3.5rem)] overflow-y-auto">{navContent}</div>
        </aside>

        {/* Mobile Drawer */}
        {drawerOpen && (
          <div className="fixed inset-0 z-30 lg:hidden flex">
            <div className="w-64 bg-white border-r border-divider h-full pt-14 overflow-y-auto">
              {navContent}
            </div>
            <div className="flex-1 bg-black/20" onClick={() => setDrawerOpen(false)} />
          </div>
        )}

        {/* Main Workspace */}
        <main className="flex-1 min-w-0 p-4 sm:p-6 lg:p-8 max-w-6xl">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

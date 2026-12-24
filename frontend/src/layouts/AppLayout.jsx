import React, { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Boxes,
  ShoppingCart,
  ArrowLeftRight,
  UserCheck,
  Flame,
  FileText,
  Users,
  Shield,
  LogOut,
  Menu,
  X,
  Bell,
  ChevronRight,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const ROUTE_TITLES = {
  '/dashboard': 'Dashboard',
  '/inventory': 'Inventory Balances',
  '/purchases': 'Purchases',
  '/transfers': 'Base Transfers',
  '/assignments': 'Personnel Assignments',
  '/expenditures': 'Asset Expenditures',
  '/audit-logs': 'Audit Logs',
  '/users': 'User Management',
};

export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [profileMenuOpen, setProfileMenuOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const navItems = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, roles: ['ADMIN', 'BASE_COMMANDER', 'LOGISTICS_OFFICER'] },
    { to: '/inventory', label: 'Inventory', icon: Boxes, roles: ['ADMIN', 'BASE_COMMANDER', 'LOGISTICS_OFFICER'] },
    { to: '/purchases', label: 'Purchases', icon: ShoppingCart, roles: ['ADMIN', 'BASE_COMMANDER', 'LOGISTICS_OFFICER'] },
    { to: '/transfers', label: 'Transfers', icon: ArrowLeftRight, roles: ['ADMIN', 'BASE_COMMANDER', 'LOGISTICS_OFFICER'] },
    { to: '/assignments', label: 'Assignments', icon: UserCheck, roles: ['ADMIN', 'BASE_COMMANDER'] },
    { to: '/expenditures', label: 'Expenditures', icon: Flame, roles: ['ADMIN', 'BASE_COMMANDER'] },
    { to: '/audit-logs', label: 'Audit Logs', icon: FileText, roles: ['ADMIN', 'BASE_COMMANDER'] },
    { to: '/users', label: 'User Management', icon: Users, roles: ['ADMIN'] },
  ].filter((item) => user && item.roles.includes(user.role));

  const currentTitle = ROUTE_TITLES[location.pathname] || 'Overview';

  const SidebarContent = () => (
    <div className="flex flex-col h-full bg-[#17243A] text-slate-100">
      <div className="px-5 py-4 border-b border-slate-700/60 flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded bg-white/10 border border-white/15 flex items-center justify-center">
            <Shield className="w-4 h-4 text-white" />
          </div>
          <div>
            <div className="text-sm font-semibold tracking-tight text-white">AssetCommand</div>
            <div className="text-[11px] text-slate-400">Logistics &amp; Accountability</div>
          </div>
        </div>
        <button
          onClick={() => setDrawerOpen(false)}
          className="lg:hidden p-1 text-slate-400 hover:text-white cursor-pointer"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setDrawerOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2 text-sm rounded transition-colors ${
                  isActive
                    ? 'bg-white/15 text-white font-medium'
                    : 'text-slate-300 hover:bg-white/5 hover:text-white'
                }`
              }
            >
              <Icon className="w-4 h-4 shrink-0" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      <div className="px-4 py-3 border-t border-slate-700/60 text-xs text-slate-300 space-y-1">
        <div className="font-medium text-white truncate">{user?.fullName}</div>
        <div className="text-[11px] text-slate-400">
          {user?.role?.replace('_', ' ')} {user?.baseCode ? `• ${user.baseCode}` : '• All Bases'}
        </div>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex bg-[#F5F7FA]">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:block w-60 shrink-0 border-r border-slate-200">
        <div className="sticky top-0 h-screen">
          <SidebarContent />
        </div>
      </aside>

      {/* Mobile Drawer */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div className="w-64 h-full">
            <SidebarContent />
          </div>
          <div
            className="flex-1 bg-[#17243A]/40"
            onClick={() => setDrawerOpen(false)}
          />
        </div>
      )}

      {/* Main Content Wrapper */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Bar */}
        <header className="h-14 bg-white border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between sticky top-0 z-30">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setDrawerOpen(true)}
              className="lg:hidden p-1.5 rounded border border-slate-200 text-[#475569] hover:text-[#17243A] cursor-pointer"
              aria-label="Open menu"
            >
              <Menu className="w-4 h-4" />
            </button>

            <nav className="flex items-center gap-1.5 text-xs text-[#475569]">
              <span className="font-medium text-[#17243A]">System</span>
              <ChevronRight className="w-3.5 h-3.5 text-slate-400" />
              <span className="font-semibold text-[#17243A]">{currentTitle}</span>
            </nav>
          </div>

          <div className="flex items-center gap-3">
            <div className="hidden sm:flex items-center gap-1.5 px-2.5 py-1 bg-[#F5F7FA] border border-slate-200 rounded text-xs text-[#475569]">
              <Bell className="w-3.5 h-3.5 text-[#17243A]" />
              <span>{user?.baseName || 'Global Command Scope'}</span>
            </div>

            <div className="relative">
              <button
                onClick={() => setProfileMenuOpen(!profileMenuOpen)}
                className="flex items-center gap-2 px-2.5 py-1.5 rounded border border-slate-200 hover:bg-slate-50 text-xs cursor-pointer"
              >
                <div className="w-6 h-6 rounded bg-[#17243A] text-white flex items-center justify-center font-semibold text-[11px]">
                  {user?.fullName?.charAt(0) || 'U'}
                </div>
                <span className="hidden sm:inline font-medium text-[#17243A]">{user?.fullName}</span>
              </button>

              {profileMenuOpen && (
                <div className="absolute right-0 mt-1.5 w-56 bg-white border border-slate-200 rounded-md shadow-sm py-2 z-40">
                  <div className="px-3.5 py-2 border-b border-slate-100">
                    <div className="text-xs font-semibold text-[#17243A]">{user?.fullName}</div>
                    <div className="text-[11px] text-[#475569] truncate">{user?.email}</div>
                    <div className="text-[11px] font-medium text-[#17243A] mt-1">
                      Role: {user?.role?.replace('_', ' ')}
                    </div>
                  </div>
                  <button
                    onClick={handleLogout}
                    className="w-full px-3.5 py-2 text-left text-xs text-red-700 hover:bg-red-50 flex items-center gap-2 cursor-pointer"
                  >
                    <LogOut className="w-3.5 h-3.5" />
                    <span>Sign Out</span>
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

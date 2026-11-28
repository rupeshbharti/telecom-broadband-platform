import { Wifi, ShieldCheck, Zap, Database } from 'lucide-react';

export default function App() {
  return (
    <div className="min-h-screen flex flex-col justify-between">
      {/* Header */}
      <header className="bg-white border-b border-gray-200 sticky top-0 z-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center space-x-3">
            <div className="w-10 h-10 rounded-xl bg-telecom-600 flex items-center justify-center text-white shadow-md shadow-telecom-200">
              <Wifi className="w-6 h-6" />
            </div>
            <div>
              <span className="text-xl font-bold tracking-tight text-gray-900">Noida Fibre</span>
              <span className="ml-2 text-xs font-semibold px-2 py-0.5 rounded-full bg-telecom-100 text-telecom-800">
                Broadband Portal
              </span>
            </div>
          </div>
          <div className="flex items-center space-x-4">
            <span className="text-sm text-gray-500">PostgreSQL 17 Connected</span>
            <div className="w-2.5 h-2.5 rounded-full bg-emerald-500 ring-4 ring-emerald-100 animate-pulse"></div>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <main className="flex-1 max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 w-full">
        <div className="text-center max-w-3xl mx-auto mb-16">
          <h1 className="text-4xl font-extrabold text-gray-900 tracking-tight sm:text-5xl">
            High-Speed Fibre Broadband & Account Management
          </h1>
          <p className="mt-4 text-lg text-gray-600">
            Compare plans across circles, recharge your account instantly, view real-time data consumption,
            and report network faults with automated deduplication.
          </p>
        </div>

        {/* Feature Grid */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
          <div className="bg-white p-6 rounded-2xl border border-gray-200 shadow-sm hover:shadow-md transition">
            <div className="w-12 h-12 rounded-xl bg-sky-100 flex items-center justify-center text-sky-600 mb-4">
              <Zap className="w-6 h-6" />
            </div>
            <h3 className="text-lg font-bold text-gray-900 mb-2">Plan Comparison & Recharges</h3>
            <p className="text-sm text-gray-600">
              Browse broadband plans tailored for Delhi, UP East, UP West, and Haryana with side-by-side comparison.
            </p>
          </div>

          <div className="bg-white p-6 rounded-2xl border border-gray-200 shadow-sm hover:shadow-md transition">
            <div className="w-12 h-12 rounded-xl bg-indigo-100 flex items-center justify-center text-indigo-600 mb-4">
              <ShieldCheck className="w-6 h-6" />
            </div>
            <h3 className="text-lg font-bold text-gray-900 mb-2">Automated Complaint Triage</h3>
            <p className="text-sm text-gray-600">
              Smart 30-minute deduplication hashing links app and call-centre tickets to prevent duplicate NOC work.
            </p>
          </div>

          <div className="bg-white p-6 rounded-2xl border border-gray-200 shadow-sm hover:shadow-md conscious">
            <div className="w-12 h-12 rounded-xl bg-emerald-100 flex items-center justify-center text-emerald-600 mb-4">
              <Database className="w-6 h-6" />
            </div>
            <h3 className="text-lg font-bold text-gray-900 mb-2">Resilient Data Normalization</h3>
            <p className="text-sm text-gray-600">
              Infers missing circles and handles unregistered towers gracefully with an audit trail and admin back-fill.
            </p>
          </div>
        </div>
      </main>

      {/* Footer */}
      <footer className="bg-white border-t border-gray-200 py-6 text-center text-sm text-gray-500">
        &copy; {new Date().getFullYear()} Noida Fibre Broadband Provider. Full-stack platform ready for development.
      </footer>
    </div>
  );
}

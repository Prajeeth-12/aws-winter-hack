import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/apiClient';
import { ErrorBanner } from '../components/StateViews';

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login(email, password);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="grid min-h-screen lg:grid-cols-12">
      {/* Editorial Left Panel */}
      <div className="relative flex flex-col justify-between bg-[#14261E] px-8 py-10 text-[#E8ECE9] lg:col-span-6 lg:px-14 lg:py-14">
        <div>
          <div className="inline-flex items-center gap-2.5 rounded-full border border-white/15 bg-white/5 px-3.5 py-1.5 text-xs font-semibold tracking-wider text-[#FDBA74] uppercase">
            Winter Relief Coordination
          </div>
          <h1 className="font-display mt-6 text-4xl leading-tight font-medium text-white sm:text-5xl">
            Every blanket tracked from drop-off to warm shelter.
          </h1>
          <p className="mt-4 max-w-md text-base leading-relaxed text-[#B8C7BE]">
            Blanket Run connects collection hubs, real-time inventory ledgers, PostGIS distance matching, and volunteer dispatch into one coordinated winter relief network.
          </p>
        </div>

        <div className="mt-10 grid grid-cols-3 gap-4 border-t border-white/15 pt-6">
          <div>
            <p className="font-mono-num text-xl font-semibold text-white">PostGIS</p>
            <p className="mt-1 text-xs text-[#9DB0A5]">Nearest-hub routing</p>
          </div>
          <div>
            <p className="font-mono-num text-xl font-semibold text-white">ACID</p>
            <p className="mt-1 text-xs text-[#9DB0A5]">Zero double-allocation</p>
          </div>
          <div>
            <p className="font-mono-num text-xl font-semibold text-white">4 Roles</p>
            <p className="mt-1 text-xs text-[#9DB0A5]">Verified chain of custody</p>
          </div>
        </div>
      </div>

      {/* Sign-In Form */}
      <div className="flex items-center justify-center bg-[#F6F5F1] px-6 py-12 lg:col-span-6">
        <div className="w-full max-w-md rounded-2xl border border-[#E2E0D8] bg-white p-8">
          <h2 className="font-display text-3xl font-medium text-[#1A1C19]">Sign in</h2>
          <p className="mt-1 text-sm text-[#5A5D57]">
            Access your Blanket Run operations workspace.
          </p>

          <div className="mt-5">
            <ErrorBanner message={error} onDismiss={() => setError('')} />
          </div>

          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <div>
              <label htmlFor="email" className="block text-sm font-semibold text-[#1A1C19]">
                Email address
              </label>
              <span id="email-hint" className="mt-0.5 block text-xs text-[#6B6E68]">
                Format: name@organization.org
              </span>
              <input
                id="email"
                name="email"
                type="email"
                required
                spellCheck="false"
                autoComplete="username"
                enterKeyHint="next"
                aria-describedby="email-hint"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1.5 w-full rounded-lg border border-[#D3D0C5] bg-white px-3.5 py-2.5 text-sm text-[#1A1C19] outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
                placeholder="admin@blanketrun.org"
              />
            </div>

            <div>
              <label htmlFor="current-password" className="block text-sm font-semibold text-[#1A1C19]">
                Password
              </label>
              <div className="relative mt-1.5">
                <input
                  id="current-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  autoComplete="current-password"
                  enterKeyHint="done"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full rounded-lg border border-[#D3D0C5] bg-white px-3.5 py-2.5 pr-11 text-sm text-[#1A1C19] outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
                  placeholder="Enter your password"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  className="absolute inset-y-0 right-0 flex items-center px-3 text-[#5A5D57] hover:text-[#1A1C19]"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="mt-2 w-full rounded-lg bg-[#1B4332] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#133024] disabled:opacity-60"
            >
              {submitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-[#5A5D57]">
            New volunteer or partner manager?{' '}
            <Link to="/register" className="font-semibold text-[#1B4332] hover:underline">
              Create an account
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}

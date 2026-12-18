import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../services/apiClient';
import { ErrorBanner } from '../components/StateViews';

export function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    role: 'DELIVERY_VOLUNTEER',
    password: '',
  });
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await register(form);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not complete registration.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#F6F5F1] px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-[#E2E0D8] bg-white p-8">
        <div className="inline-flex items-center gap-2 rounded-full bg-[#EFECE3] px-3 py-1 text-[11px] font-semibold tracking-wider text-[#1B4332] uppercase">
          Blanket Run Onboarding
        </div>
        <h1 className="font-display mt-3 text-3xl font-medium text-[#1A1C19]">Create account</h1>
        <p className="mt-1 text-sm text-[#5A5D57]">
          Join as a delivery volunteer, collection manager, or shelter coordinator.
        </p>

        <div className="mt-4">
          <ErrorBanner message={error} onDismiss={() => setError('')} />
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div>
            <label htmlFor="fullname" className="block text-sm font-semibold text-[#1A1C19]">
              Full name
            </label>
            <input
              id="fullname"
              name="fullname"
              type="text"
              required
              autoComplete="name"
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              className="mt-1.5 w-full rounded-lg border border-[#D3D0C5] px-3.5 py-2.5 text-sm outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
              placeholder="Jordan Rivera"
            />
          </div>

          <div>
            <label htmlFor="reg-email" className="block text-sm font-semibold text-[#1A1C19]">
              Email address
            </label>
            <input
              id="reg-email"
              name="email"
              type="email"
              required
              spellCheck="false"
              autoComplete="username"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              className="mt-1.5 w-full rounded-lg border border-[#D3D0C5] px-3.5 py-2.5 text-sm outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
              placeholder="jordan@example.org"
            />
          </div>

          <div>
            <label htmlFor="phone" className="block text-sm font-semibold text-[#1A1C19]">
              Phone number <span className="font-normal text-[#6B6E68]">(optional)</span>
            </label>
            <input
              id="phone"
              name="phone"
              type="tel"
              autoComplete="tel"
              value={form.phone}
              onChange={(e) => setForm({ ...form, phone: e.target.value })}
              className="mt-1.5 w-full rounded-lg border border-[#D3D0C5] px-3.5 py-2.5 text-sm outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
              placeholder="+1 555 0199"
            />
          </div>

          <div>
            <label htmlFor="role" className="block text-sm font-semibold text-[#1A1C19]">
              Operational role
            </label>
            <select
              id="role"
              name="role"
              value={form.role}
              onChange={(e) => setForm({ ...form, role: e.target.value })}
              className="mt-1.5 w-full rounded-lg border border-[#D3D0C5] bg-white px-3.5 py-2.5 text-sm outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
            >
              <option value="DELIVERY_VOLUNTEER">Delivery Volunteer</option>
              <option value="COLLECTION_MANAGER">Collection Point Manager</option>
              <option value="SHELTER_MANAGER">Shelter Manager</option>
            </select>
          </div>

          <div>
            <label htmlFor="new-password" className="block text-sm font-semibold text-[#1A1C19]">
              Password
            </label>
            <span id="pw-hint" className="mt-0.5 block text-xs text-[#6B6E68]">
              Minimum 8 characters
            </span>
            <div className="relative mt-1.5">
              <input
                id="new-password"
                name="password"
                type={showPassword ? 'text' : 'password'}
                required
                minLength={8}
                autoComplete="new-password"
                aria-describedby="pw-hint"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                className="w-full rounded-lg border border-[#D3D0C5] px-3.5 py-2.5 pr-11 text-sm outline-none focus:border-[#1B4332] focus:ring-2 focus:ring-[#1B4332]/15"
                placeholder="At least 8 characters"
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
            {submitting ? 'Creating account...' : 'Create Account'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-[#5A5D57]">
          Already registered?{' '}
          <Link to="/login" className="font-semibold text-[#1B4332] hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}

const TONE_MAP = {
  OPEN: 'bg-[#FFF7ED] text-[#9A3412] border-[#FED7AA]',
  AVAILABLE: 'bg-[#ECFDF5] text-[#065F46] border-[#A7F3D0]',
  PARTIALLY_ALLOCATED: 'bg-[#FEF3C7] text-[#92400E] border-[#FDE68A]',
  FULLY_ALLOCATED: 'bg-[#EFF6FF] text-[#1E40AF] border-[#BFDBFE]',
  CLAIMED: 'bg-[#EFF6FF] text-[#1E40AF] border-[#BFDBFE]',
  PICKED_UP: 'bg-[#EFF6FF] text-[#1E40AF] border-[#BFDBFE]',
  IN_TRANSIT: 'bg-[#FEF3C7] text-[#92400E] border-[#FDE68A]',
  IN_DELIVERY: 'bg-[#FEF3C7] text-[#92400E] border-[#FDE68A]',
  DELIVERED: 'bg-[#ECFDF5] text-[#065F46] border-[#A7F3D0]',
  CONFIRMED: 'bg-[#1B4332] text-white border-[#1B4332]',
  FULFILLED: 'bg-[#1B4332] text-white border-[#1B4332]',
  GOOD: 'bg-[#ECFDF5] text-[#065F46] border-[#A7F3D0]',
  FAIR: 'bg-[#FEF3C7] text-[#92400E] border-[#FDE68A]',
  DAMAGED: 'bg-[#FEF2F2] text-[#991B1B] border-[#FECACA]',
  CANCELLED: 'bg-[#F3F4F6] text-[#4B5563] border-[#E5E7EB]',
  URGENT: 'bg-[#C2410C] text-white border-[#C2410C]',
  HIGH: 'bg-[#FFF7ED] text-[#9A3412] border-[#FDBA74]',
  MEDIUM: 'bg-[#F3F4F6] text-[#374151] border-[#D1D5DB]',
  LOW: 'bg-[#F9FAFB] text-[#6B7280] border-[#E5E7EB]',
  ACTIVE: 'bg-[#ECFDF5] text-[#065F46] border-[#A7F3D0]',
  INACTIVE: 'bg-[#F3F4F6] text-[#4B5563] border-[#E5E7EB]',
};

export function StatusBadge({ value, label }) {
  const key = String(value || '').toUpperCase();
  const tone = TONE_MAP[key] || 'bg-[#F3F4F6] text-[#374151] border-[#E5E7EB]';
  const text = label || key.replaceAll('_', ' ');

  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-semibold tracking-wide uppercase ${tone}`}
    >
      {text}
    </span>
  );
}

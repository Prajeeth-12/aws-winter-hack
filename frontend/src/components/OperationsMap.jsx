import { useEffect, useRef } from 'react';
import L from 'leaflet';

function createPinIcon(color, label) {
  return L.divIcon({
    className: 'blanket-run-pin',
    html: `<div style="display:flex;align-items:center;justify-content:center;width:28px;height:28px;border-radius:9999px;background:${color};color:#fff;font-family:'Plus Jakarta Sans',sans-serif;font-size:11px;font-weight:700;border:2px solid #fff;box-shadow:0 2px 6px rgba(0,0,0,0.28);">${label}</div>`,
    iconSize: [28, 28],
    iconAnchor: [14, 14],
    popupAnchor: [0, -14],
  });
}

export function OperationsMap({ collectionPoints = [], shelters = [], heightClass = 'h-[360px]' }) {
  const containerRef = useRef(null);
  const mapRef = useRef(null);
  const layerGroupRef = useRef(null);

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

    const map = L.map(containerRef.current, {
      center: [47.6062, -122.3321],
      zoom: 11,
      scrollWheelZoom: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19,
    }).addTo(map);

    mapRef.current = map;
    layerGroupRef.current = L.layerGroup().addTo(map);

    return () => {
      map.remove();
      mapRef.current = null;
      layerGroupRef.current = null;
    };
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    const group = layerGroupRef.current;
    if (!map || !group) return;

    group.clearLayers();
    const bounds = [];

    collectionPoints.forEach((cp) => {
      if (cp.latitude == null || cp.longitude == null) return;
      const marker = L.marker([cp.latitude, cp.longitude], {
        icon: createPinIcon('#1B4332', 'H'),
      });
      marker.bindPopup(
        `<div style="font-family:'Plus Jakarta Sans',sans-serif;min-width:170px;">
          <div style="font-size:10px;font-weight:700;text-transform:uppercase;color:#1B4332;letter-spacing:0.05em;">Collection Hub</div>
          <div style="font-weight:700;font-size:13px;margin-top:2px;">${cp.name}</div>
          <div style="font-size:12px;color:#5A5D57;">${cp.address}, ${cp.city}</div>
          <div style="font-size:11px;margin-top:4px;color:#1A1C19;">Capacity: <strong>${cp.capacityUnits}</strong> units</div>
        </div>`
      );
      marker.addTo(group);
      bounds.push([cp.latitude, cp.longitude]);
    });

    shelters.forEach((s) => {
      if (s.latitude == null || s.longitude == null) return;
      const marker = L.marker([s.latitude, s.longitude], {
        icon: createPinIcon('#C2410C', 'S'),
      });
      marker.bindPopup(
        `<div style="font-family:'Plus Jakarta Sans',sans-serif;min-width:170px;">
          <div style="font-size:10px;font-weight:700;text-transform:uppercase;color:#C2410C;letter-spacing:0.05em;">Partner Shelter</div>
          <div style="font-weight:700;font-size:13px;margin-top:2px;">${s.name}</div>
          <div style="font-size:12px;color:#5A5D57;">${s.address}, ${s.city}</div>
          <div style="font-size:11px;margin-top:4px;color:#1A1C19;">Beds/Cap: <strong>${s.capacity}</strong></div>
        </div>`
      );
      marker.addTo(group);
      bounds.push([s.latitude, s.longitude]);
    });

    if (bounds.length > 0) {
      map.fitBounds(bounds, { padding: [36, 36], maxZoom: 13 });
    }
  }, [collectionPoints, shelters]);

  return (
    <div className="overflow-hidden rounded-xl border border-[#E2E0D8] bg-white">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#EFECE3] px-4 py-3">
        <div>
          <h3 className="text-sm font-semibold text-[#1A1C19]">Live Relief Network Map</h3>
          <p className="text-xs text-[#5A5D57]">OpenStreetMap coordinates used by PostGIS distance matching</p>
        </div>
        <div className="flex items-center gap-4 text-xs font-medium text-[#4B4E48]">
          <span className="inline-flex items-center gap-1.5">
            <span className="inline-flex h-4 w-4 items-center justify-center rounded-full bg-[#1B4332] text-[9px] font-bold text-white">
              H
            </span>
            Collection Hubs ({collectionPoints.length})
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="inline-flex h-4 w-4 items-center justify-center rounded-full bg-[#C2410C] text-[9px] font-bold text-white">
              S
            </span>
            Shelters ({shelters.length})
          </span>
        </div>
      </div>
      <div ref={containerRef} className={`w-full ${heightClass}`} />
    </div>
  );
}

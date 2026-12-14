import * as L from 'leaflet';
import { LatLng, MapAdapter, MapHandle } from './map-adapter';

/** Adaptateur de cartographie : Leaflet avec les tuiles d'OpenStreetMap. */
export class LeafletMapAdapter implements MapAdapter {
  private static readonly GATINEAU_PARK: LatLng = [45.5, -75.85];

  create(element: HTMLElement): MapHandle {
    const map = L.map(element).setView(LeafletMapAdapter.GATINEAU_PARK, 11);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18,
      attribution: '&copy; contributeurs OpenStreetMap',
    }).addTo(map);
    const trailLayer = L.layerGroup().addTo(map);
    let meetingMarker: L.CircleMarker | null = null;

    return {
      showTrail(route: LatLng[][], start: LatLng | null) {
        trailLayer.clearLayers();
        const lines = route.filter((segment) => segment.length >= 2);
        if (lines.length > 0) {
          const polyline = L.polyline(lines, { color: '#c0392b', weight: 4 }).addTo(trailLayer);
          map.fitBounds(polyline.getBounds(), { padding: [20, 20] });
        } else if (start) {
          map.setView(start, 14);
        }
        if (start) {
          L.circleMarker(start, { radius: 7, color: '#2f6b3a', fillColor: '#2f6b3a', fillOpacity: 1 })
            .bindTooltip('Départ du sentier').addTo(trailLayer);
        }
      },
      showMeetingPoint(point: LatLng | null) {
        meetingMarker?.remove();
        meetingMarker = null;
        if (point) {
          meetingMarker = L.circleMarker(point, { radius: 9, color: '#1f4e9c', fillColor: '#3b82f6', fillOpacity: 0.9 })
            .bindTooltip('Point de rencontre', { permanent: true, direction: 'top' })
            .addTo(map);
        }
      },
      onClick(handler: (point: LatLng) => void) {
        map.on('click', (event: L.LeafletMouseEvent) => handler([event.latlng.lat, event.latlng.lng]));
      },
      destroy() {
        map.remove();
      },
    };
  }
}

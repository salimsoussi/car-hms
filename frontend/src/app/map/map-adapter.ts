import { InjectionToken } from '@angular/core';

export type LatLng = [number, number];

/**
 * Port vers le service de cartographie. Le reste de l'application ne connaît que cette interface :
 * changer de fournisseur de cartes demande seulement une nouvelle implémentation (voir leaflet-map.adapter.ts).
 */
export interface MapAdapter {
  /** Crée une carte dans l'élément donné. */
  create(element: HTMLElement): MapHandle;
}

export interface MapHandle {
  /** Affiche le tracé du sentier (segments) et son point de départ. */
  showTrail(route: LatLng[][], start: LatLng | null): void;
  /** Affiche (ou retire) le point de rencontre. */
  showMeetingPoint(point: LatLng | null): void;
  /** Appelé quand l'utilisateur clique sur la carte. */
  onClick(handler: (point: LatLng) => void): void;
  destroy(): void;
}

export const MAP_ADAPTER = new InjectionToken<MapAdapter>('MAP_ADAPTER');

import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';

import { routes } from './app.routes';
import { LeafletMapAdapter } from './map/leaflet-map.adapter';
import { MAP_ADAPTER } from './map/map-adapter';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(),
    // Fournisseur de cartes : seule cette ligne (et l'adaptateur) change si on remplace Leaflet/OpenStreetMap.
    { provide: MAP_ADAPTER, useClass: LeafletMapAdapter },
  ],
};

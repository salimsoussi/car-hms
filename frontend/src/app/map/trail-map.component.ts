import {
  AfterViewInit, Component, ElementRef, OnChanges, OnDestroy, ViewChild, inject, input, output,
} from '@angular/core';
import { LatLng, MAP_ADAPTER, MapHandle } from './map-adapter';

/** Carte d'un sentier : tracé, point de départ et point de rencontre (cliquable si editable). */
@Component({
  selector: 'app-trail-map',
  template: `<div #map class="map"></div>
    @if (editable()) { <p class="muted">Cliquez sur la carte pour choisir le point de rencontre.</p> }`,
  styles: [`.map { height: 320px; border-radius: 10px; border: 1px solid #ddd6c8; }`],
})
export class TrailMapComponent implements AfterViewInit, OnChanges, OnDestroy {
  readonly route = input<number[][][]>([]);
  readonly start = input<LatLng | null>(null);
  readonly meetingPoint = input<LatLng | null>(null);
  readonly editable = input(false);
  readonly meetingPointChange = output<LatLng>();

  @ViewChild('map') private element!: ElementRef<HTMLElement>;
  private adapter = inject(MAP_ADAPTER);
  private handle: MapHandle | null = null;

  ngAfterViewInit() {
    this.handle = this.adapter.create(this.element.nativeElement);
    this.handle.onClick((point) => {
      if (this.editable()) this.meetingPointChange.emit(point);
    });
    this.refresh();
  }

  ngOnChanges() {
    this.refresh();
  }

  ngOnDestroy() {
    this.handle?.destroy();
  }

  private refresh() {
    if (!this.handle) return;
    this.handle.showTrail((this.route() ?? []) as LatLng[][], this.start());
    this.handle.showMeetingPoint(this.meetingPoint());
  }
}

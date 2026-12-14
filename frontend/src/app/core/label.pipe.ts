import { Pipe, PipeTransform } from '@angular/core';
import { LABELS } from './models';

/** Affiche le libellé français d'une valeur d'énumération (FACILE -> Facile). */
@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return value ? LABELS[value] ?? value : '';
  }
}

/** « 2026-12-20T09:00:00 » -> « 20 déc. 2026, 09 h 00 ». */
@Pipe({ name: 'when' })
export class WhenPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    if (!value) return '';
    const d = new Date(value);
    return d.toLocaleDateString('fr-CA', { day: 'numeric', month: 'short', year: 'numeric' }) +
      ', ' + d.toLocaleTimeString('fr-CA', { hour: '2-digit', minute: '2-digit' });
  }
}

/** « PT3H30M » -> « 3 h 30 ». */
@Pipe({ name: 'duration' })
export class DurationPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    const m = /PT(?:(\d+)H)?(?:(\d+)M)?/.exec(value ?? '');
    if (!m) return value ?? '';
    const h = m[1] ?? '0';
    const min = m[2] ? ` ${m[2].padStart(2, '0')}` : '';
    return `${h} h${min}`;
  }
}

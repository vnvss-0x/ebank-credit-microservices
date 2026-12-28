import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CHANNEL_LABEL, CreditRequest, STATUS_LABEL } from './models';

/** Trajet d'un dossier : du depot a la decision. */
@Component({
  selector: 'app-dossier-track',
  imports: [DatePipe],
  template: `
    @let r = request();
    <ol [class]="r.status">
      <li class="done">
        <b>Déposée depuis {{ CHANNEL_LABEL[r.channel] }}</b>
        <span>{{ r.createdAt | date: 'd MMM yyyy, HH:mm' }}</span>
      </li>
      <li [class.done]="r.decidedAt">
        @if (r.decidedAt) {
          <b>{{ STATUS_LABEL[r.status] }}</b>
          <span>{{ r.decidedAt | date: 'd MMM yyyy, HH:mm' }}</span>
        } @else {
          <b>Décision du conseiller</b><span>À venir</span>
        }
      </li>
    </ol>
  `,
  styles: `
    ol { --event: var(--brand); display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 1px; margin: 0; padding: 0; list-style: none; border-radius: 8px; overflow: hidden; background: var(--line); font-size: .83rem; }
    ol.ACCEPTED { --event: var(--mint); } ol.REJECTED { --event: var(--brick); }
    li { position: relative; padding: 10px 10px 10px 25px; background: #f2f7fd; color: var(--muted); }
    li::before { content: ''; position: absolute; top: 15px; left: 10px; width: 8px; height: 8px; border: 1px solid #8aa2bd; border-radius: 50%; }
    li.done::before { border-color: var(--event); background: var(--event); }
    b, span { display: block; } b { color: var(--ink); font-weight: 700; }
    @media (max-width: 420px) { ol { grid-template-columns: 1fr; } }
  `,
})
export class DossierTrack {
  request = input.required<CreditRequest>();
  STATUS_LABEL = STATUS_LABEL;
  CHANNEL_LABEL = CHANNEL_LABEL;
}

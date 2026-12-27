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
    ol { --c: var(--saffron); display: grid; grid-template-columns: 1fr 1fr; margin: 0; padding: 0; list-style: none; font-size: 14px; }
    ol.ACCEPTED { --c: var(--mint); } ol.REJECTED { --c: var(--brick); }
    li { position: relative; padding: 20px 12px 0 0; color: var(--muted); }
    li::before { content: ''; position: absolute; top: 0; left: 0; width: 12px; height: 12px; border: 2px solid #b9bbd6; background: var(--paper); transform: rotate(45deg); }
    li:first-child::after { content: ''; position: absolute; top: 5px; left: 20px; right: 8px; height: 2px; background: repeating-linear-gradient(90deg, #b9bbd6 0 6px, transparent 6px 12px); }
    li.done::before { background: var(--c); border-color: var(--c); }
    .ACCEPTED li:first-child::after, .REJECTED li:first-child::after { background: var(--c); }
    b, span { display: block; } b { color: var(--ink); font-weight: 600; }
  `,
})
export class DossierTrack {
  request = input.required<CreditRequest>();
  STATUS_LABEL = STATUS_LABEL;
  CHANNEL_LABEL = CHANNEL_LABEL;
}

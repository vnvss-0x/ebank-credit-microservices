import { Component, input } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { AuditEntry, CHANNEL_LABEL, STATUS_LABEL } from './models';

/** Evenements d'audit d'un dossier, dans l'ordre. */
@Component({
  selector: 'app-history',
  imports: [DatePipe, DecimalPipe],
  template: `
    <ol>
      @for (e of entries(); track e.eventId) {
        <li [class]="e.status">
          <b>{{ e.type === 'CREDIT_SUBMITTED' ? 'Dépôt' : 'Décision' }}</b>
          <time>{{ e.occurredAt | date: 'd MMM yyyy, HH:mm:ss' }}</time>
          @if (e.type === 'CREDIT_SUBMITTED') {
            <p>{{ e.amount | number }} DH sur {{ e.durationMonths }} mois, par {{ e.actor }} depuis {{ CHANNEL_LABEL[e.channel] }}</p>
          } @else {
            <p>{{ STATUS_LABEL[e.status] }} par {{ e.actor }}. Motif : {{ e.reason }}</p>
          }
        </li>
      }
    </ol>
  `,
  styles: `
    ol { margin: 0; padding: 0; list-style: none; }
    li { position: relative; padding: 0 0 22px 28px; --c: var(--saffron); }
    li.ACCEPTED { --c: var(--mint); } li.REJECTED { --c: var(--brick); }
    li::before { content: ''; position: absolute; left: 2px; top: 6px; width: 10px; height: 10px; background: var(--c); transform: rotate(45deg); z-index: 1; }
    li:not(:last-child)::after { content: ''; position: absolute; left: 6px; top: 12px; bottom: -6px; width: 2px; background: var(--line); }
    b { margin-right: 10px; } time { color: var(--muted); font-size: 14px; }
  `,
})
export class History {
  entries = input.required<AuditEntry[]>();
  STATUS_LABEL = STATUS_LABEL;
  CHANNEL_LABEL = CHANNEL_LABEL;
}

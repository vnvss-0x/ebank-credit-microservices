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
          <time>{{ e.occurredAt | date: 'd MMM yyyy, HH:mm:ss' }}</time>
          <div>
            <b>{{ e.type === 'CREDIT_SUBMITTED' ? 'Dépôt' : 'Décision' }}</b>
            @if (e.type === 'CREDIT_SUBMITTED') {
              <p>{{ e.amount | number }} DH sur {{ e.durationMonths }} mois, par {{ e.actor }} depuis {{ CHANNEL_LABEL[e.channel] }}</p>
            } @else {
              <p>{{ STATUS_LABEL[e.status] }} par {{ e.actor }}. Motif de la décision : {{ e.reason }}</p>
            }
          </div>
        </li>
      }
    </ol>
  `,
  styles: `
    ol { margin: 0; padding: 0; list-style: none; }
    li { --event: var(--brand); display: grid; grid-template-columns: minmax(114px, .35fr) minmax(0, 1fr); gap: 7px 13px; padding: 10px 5px 10px 11px; border-left: 2px solid var(--event); }
    li + li { border-top: 1px solid var(--line); }
    li.ACCEPTED { --event: var(--mint); } li.REJECTED { --event: var(--brick); }
    time { color: var(--muted); font-size: .81rem; }
    p { margin-top: 3px; overflow-wrap: anywhere; }
    @media (max-width: 450px) { li { grid-template-columns: 1fr; gap: 3px; } }
  `,
})
export class History {
  entries = input.required<AuditEntry[]>();
  STATUS_LABEL = STATUS_LABEL;
  CHANNEL_LABEL = CHANNEL_LABEL;
}

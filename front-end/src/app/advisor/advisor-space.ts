import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Subject, catchError, forkJoin, switchMap, timer } from 'rxjs';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { EbankApi, Period } from '../core/api';
import { Flash, errorText } from '../core/error';
import { History } from '../core/history';
import { AuditEntry, CHANNEL_LABEL, Channel, CreditRequest, CreditStats, CreditStatus, STATUS_LABEL } from '../core/models';

type Tab = 'dashboard' | 'audit';

@Component({
  selector: 'app-advisor-space',
  imports: [
    FormsModule, DatePipe, DecimalPipe, History,
    MatButtonModule, MatFormFieldModule, MatIconModule, MatInputModule, MatProgressBarModule,
    MatSidenavModule, MatTableModule, MatTooltipModule,
  ],
  templateUrl: './advisor-space.html',
  styleUrl: './advisor-space.css',
})
export class AdvisorSpace {
  private readonly api = inject(EbankApi);
  private readonly periodsToLoad = new Subject<Period>();
  readonly deciding = signal(false);
  readonly statusLabel = (status: CreditStatus) => STATUS_LABEL[status];
  readonly channelLabel = (channel: Channel) => CHANNEL_LABEL[channel];
  periods = [{ label: 'Toutes les dates', days: 0 }, { label: 'Aujourd’hui', days: 1 }, { label: '7 jours', days: 7 }, { label: '30 jours', days: 30 }];
  reasons = ['Revenus réguliers, dossier complet', 'Endettement trop élevé', 'Pièces manquantes'];

  tab = signal<Tab>('dashboard');
  stats = signal<CreditStats | null>(null);
  requests = signal<CreditRequest[]>([]);
  status = signal<CreditStatus | null>(null);
  search = signal('');
  selected = signal<CreditRequest | null>(null);
  selectedHistory = signal<AuditEntry[]>([]);
  history = signal<AuditEntry[] | null>(null);
  flash = signal<Flash>(null);
  days = signal<number | null>(0);

  /** Les trois compteurs servent aussi de filtre. */
  segments = computed(() => {
    const s = this.stats();
    return [
      { status: 'PENDING' as const, label: 'En attente', count: s?.pending ?? 0 },
      { status: 'ACCEPTED' as const, label: 'Acceptées', count: s?.accepted ?? 0 },
      { status: 'REJECTED' as const, label: 'Refusées', count: s?.refused ?? 0 },
    ];
  });
  visible = computed(() => {
    const q = this.search().trim().toLowerCase();
    return this.requests().filter((r) => (!this.status() || r.status === this.status())
      && (!q || r.reference.toLowerCase().includes(q) || r.clientName?.toLowerCase().includes(q)));
  });

  from = '';
  to = '';
  reason = '';
  auditReference = '';

  constructor() {
    this.periodsToLoad.pipe(
      switchMap((period) => forkJoin({
        stats: this.api.stats(period),
        requests: this.api.requests(period),
      }).pipe(catchError((error) => {
        this.fail(error);
        return EMPTY;
      }))),
      takeUntilDestroyed(),
    ).subscribe(({ stats, requests }) => {
      this.stats.set(stats);
      this.requests.set(requests);
    });
    timer(0, 5000).pipe(takeUntilDestroyed()).subscribe(() => this.refresh());
  }

  show(tab: Tab) {
    this.tab.set(tab);
    this.flash.set(null);
  }

  refresh() {
    if (this.from && this.to && this.from > this.to) {
      this.flash.set({ ok: false, text: 'La fin de la période doit suivre son début.' });
      return;
    }
    this.periodsToLoad.next(this.period());
  }

  setDays(days: number) {
    this.days.set(days);
    this.to = days ? isoDay(new Date()) : '';
    const start = new Date();
    start.setDate(start.getDate() - days + 1);
    this.from = days ? isoDay(start) : '';
    this.refresh();
  }

  customPeriod(bound: 'from' | 'to', date: string) {
    this[bound] = date;
    this.days.set(null);
    this.flash.set(null);
    this.refresh();
  }

  toggle(status: CreditStatus) { this.status.update((s) => (s === status ? null : status)); }

  open(r: CreditRequest) {
    this.selected.set(r);
    this.selectedHistory.set([]);
    this.reason = '';
    this.flash.set(null);
    this.api.audit(r.reference).subscribe({
      next: (entries) => {
        if (this.selected()?.reference === r.reference) this.selectedHistory.set(entries);
      },
      error: () => {},
    });
  }

  decide(accepted: boolean) {
    const reference = this.selected()?.reference;
    if (!reference || !this.reason.trim() || this.deciding()) return;
    this.deciding.set(true);
    this.api.decide(reference, accepted, this.reason).subscribe({
      next: () => {
        this.deciding.set(false);
        this.flash.set({ ok: true, text: `Demande ${reference} ${accepted ? 'acceptée' : 'refusée'}` });
        this.selected.set(null);
        this.refresh();
      },
      error: (error) => {
        this.deciding.set(false);
        if (error.status === 409) this.selected.set(null);
        this.fail(error);
        this.refresh();
      },
    });
  }

  searchAudit() {
    this.api.audit(this.auditReference.trim()).subscribe({ next: (v) => this.history.set(v), error: (e) => this.fail(e) });
  }

  delay(seconds: number | null | undefined): string {
    if (seconds == null) return 'Aucune décision';
    const d = Math.floor(seconds / 86400), h = Math.floor((seconds % 86400) / 3600), m = Math.floor((seconds % 3600) / 60);
    if (d) return `${d} j ${h} h`;
    if (h) return `${h} h ${m} min`;
    return m ? `${m} min ${seconds % 60} s` : `${seconds} s`;
  }

  /** Journees completes dans le fuseau du navigateur, jour de fin inclus. */
  private period(): Period {
    const period: Period = {};
    if (this.from) period.from = new Date(this.from + 'T00:00').toISOString();
    if (this.to) {
      const end = new Date(this.to + 'T00:00');
      end.setDate(end.getDate() + 1);
      period.to = end.toISOString();
    }
    return period;
  }

  private fail(e: unknown) { this.flash.set({ ok: false, text: errorText(e) }); }
}

function isoDay(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

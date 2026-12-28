import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatStepperModule } from '@angular/material/stepper';
import { EbankApi } from '../core/api';
import { auth } from '../core/auth';
import { DossierTrack } from '../core/dossier-track';
import { Flash, errorText } from '../core/error';
import { BankAccount, CreditRequest, LinkCode, LinkStatus, Notification, STATUS_LABEL } from '../core/models';

type Tab = 'credits' | 'notifications' | 'telegram';
type CreditDraft = { readonly key: string; readonly amount: number; readonly months: number };

@Component({
  selector: 'app-client-space',
  imports: [
    FormsModule, DatePipe, DecimalPipe, DossierTrack,
    MatBadgeModule, MatButtonModule, MatExpansionModule, MatFormFieldModule, MatIconModule,
    MatInputModule, MatProgressBarModule, MatStepperModule,
  ],
  templateUrl: './client-space.html',
  styleUrl: './client-space.css',
})
export class ClientSpace {
  private readonly api = inject(EbankApi);
  private readonly seenKey = `ebank-notifications:${auth.subject}`;
  STATUS_LABEL = STATUS_LABEL;
  firstName = auth.firstName;
  amounts = [20000, 50000, 80000, 150000];

  tab = signal<Tab>('credits');
  accounts = signal<BankAccount[]>([]);
  requests = signal<CreditRequest[]>([]);
  notifications = signal<Notification[]>([]);
  link = signal<LinkStatus | null>(null);
  linkCode = signal<LinkCode | null>(null);
  flash = signal<Flash>(null);
  step = signal<'form' | 'review' | 'done'>('form');
  sent = signal<CreditRequest | null>(null);
  sending = signal(false);
  copied = signal(false);
  seen = signal(readSeen(this.seenKey));
  draft = signal<CreditDraft | null>(null);
  unread = computed(() => this.notifications().filter((n) => n.createdAt > this.seen()).length);

  amount: number | null = 50000;
  duration: number | null = 24;

  constructor() {
    this.refresh();
    const timer = setInterval(() => this.refresh(), 5000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  show(tab: Tab) {
    this.tab.set(tab);
    this.flash.set(null);
    if (tab === 'notifications') this.markSeen();
  }

  refresh() {
    if (!this.accounts().length) this.api.accounts().subscribe({ next: (v) => this.accounts.set(v), error: () => {} });
    this.api.myRequests().subscribe({ next: (v) => this.requests.set(v), error: (e) => this.fail(e) });
    this.api.notifications().subscribe({
      next: (v) => { this.notifications.set(v); if (this.tab() === 'notifications') this.markSeen(); }, error: () => {},
    });
    this.api.linkStatus().subscribe({
      next: (v) => { this.link.set(v); if (v.linked) this.linkCode.set(null); }, error: () => {},
    });
  }

  review() {
    const amount = this.amount;
    const months = this.duration;
    if (amount === null || !Number.isFinite(amount) || amount < 1000 || amount > 500000
      || months === null || !Number.isInteger(months) || months < 6 || months > 84) {
      this.flash.set({ ok: false, text: 'Vérifiez le montant et la durée.' });
      return;
    }
    this.flash.set(null);
    this.draft.set({ amount, months, key: crypto.randomUUID() });
    this.step.set('review');
  }

  confirm() {
    const request = this.draft();
    if (!request || this.step() !== 'review' || this.sending()) return;
    this.sending.set(true);
    this.api.submit(request.amount, request.months, request.key).subscribe({
      next: (saved) => {
        this.sent.set(saved);
        this.sending.set(false);
        this.step.set('done');
        this.refresh();
      },
      error: (error) => {
        this.fail(error);
        this.sending.set(false);
      },
    });
  }

  newCode() { this.api.newLinkCode().subscribe({ next: (c) => this.linkCode.set(c), error: (e) => this.fail(e) }); }

  unlink() { this.api.unlink().subscribe({ next: () => this.refresh(), error: (e) => this.fail(e) }); }

  copy(text: string) {
    navigator.clipboard.writeText(text).then(() => {
      this.copied.set(true);
      setTimeout(() => this.copied.set(false), 2000);
    }, () => {});
  }

  private markSeen() {
    const last = this.notifications()[0]?.createdAt;
    if (!last) return;
    this.seen.set(last);
    try { localStorage.setItem(this.seenKey, last); } catch { /* stockage indisponible */ }
  }

  private fail(e: unknown) { this.flash.set({ ok: false, text: errorText(e) }); }
}

function readSeen(key: string): string {
  try { return localStorage.getItem(key) ?? ''; } catch { return ''; }
}

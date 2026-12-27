import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AuditEntry, BankAccount, CreditRequest, CreditStats, LinkCode, LinkStatus, Notification } from './models';

export type Period = { from?: string; to?: string };

/** Tous les appels passent par la gateway : /api -> http://localhost:9080 */
@Injectable({ providedIn: 'root' })
export class EbankApi {
  private http = inject(HttpClient);

  // client
  accounts() { return this.http.get<BankAccount[]>('/api/accounts/me'); }
  submit(amount: number, durationMonths: number, confirmationId: string) {
    return this.http.post<CreditRequest>('/api/credit-requests', { amount, durationMonths }, {
      headers: { 'Idempotency-Key': confirmationId },
    });
  }
  myRequests() { return this.http.get<CreditRequest[]>('/api/credit-requests/mine'); }
  notifications() { return this.http.get<Notification[]>('/api/notifications'); }
  linkStatus() { return this.http.get<LinkStatus>('/api/telegram-link'); }
  newLinkCode() { return this.http.post<LinkCode>('/api/telegram-link/code', null); }
  unlink() { return this.http.delete<void>('/api/telegram-link'); }

  // conseiller
  requests(period: Period) { return this.http.get<CreditRequest[]>('/api/credit-requests', { params: period }); }
  stats(period: Period) { return this.http.get<CreditStats>('/api/credit-requests/stats', { params: period }); }
  decide(reference: string, accepted: boolean, reason: string) {
    return this.http.put<CreditRequest>(`/api/credit-requests/${encodeURIComponent(reference)}/decision`, { accepted, reason });
  }
  audit(reference: string) { return this.http.get<AuditEntry[]>(`/api/audit/${encodeURIComponent(reference)}`); }
}

import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { auth } from './core/auth';
import { ClientSpace } from './client/client-space';
import { AdvisorSpace } from './advisor/advisor-space';

@Component({
  selector: 'app-root',
  imports: [ClientSpace, AdvisorSpace, MatButtonModule, MatIconModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  auth = auth;
  readonly advisor = auth.hasRole('ADVISOR');
  readonly client = auth.hasRole('CLIENT');
}

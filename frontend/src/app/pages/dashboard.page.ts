import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ToastService } from '../components/toast.component';
import { FeatureFlagResponse } from '../models/feature-flag.models';
import { FeatureFlagService } from '../services/feature-flag.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <section class="page">
      <div class="page-heading">
        <div>
          <h1>Minhas Flags</h1>
          <p>{{ subtitle }}</p>
        </div>
        <a routerLink="/nova" class="button primary">+ Nova flag</a>
      </div>

      <div class="loading" *ngIf="loading">Carregando flags...</div>

      <div class="empty card" *ngIf="!loading && errorMessage">
        <div class="empty-icon" aria-hidden="true">!</div>
        <h2>Não foi possível carregar as flags</h2>
        <p>{{ errorMessage }}</p>
        <button type="button" class="button primary" (click)="loadFlags()">
          Tentar novamente
        </button>
      </div>

      <div class="empty card" *ngIf="!loading && !errorMessage && flags.length === 0">
        <div class="empty-icon" aria-hidden="true">⚑</div>
        <h2>Nenhuma flag cadastrada</h2>
        <p>Crie sua primeira feature flag para começar a controlar releases.</p>
        <a routerLink="/nova" class="button primary">Criar primeira flag</a>
      </div>

      <div class="flag-grid" *ngIf="!loading && !errorMessage && flags.length > 0">
        <a
          class="card flag-card"
          *ngFor="let flag of flags; trackBy: trackByChave"
          [routerLink]="['/flags', flag.chave]"
        >
          <div class="flag-top">
            <code>{{ flag.chave }}</code>
            <span
              class="status-dot"
              [class.on]="flag.ativa"
              [attr.title]="flag.ativa ? 'Ativa' : 'Inativa'"
            ></span>
          </div>

          <p class="description" *ngIf="flag.descricao">{{ flag.descricao }}</p>

          <div class="rollout-line">
            <span>Rollout</span>
            <strong>{{ flag.percentualRollout }}%</strong>
          </div>

          <div class="progress">
            <span [style.width.%]="flag.percentualRollout"></span>
          </div>

          <footer>{{ formatVipCount(flag.usuariosVip.length) }}</footer>
        </a>
      </div>
    </section>
  `,
})
export class DashboardPage implements OnInit {
  private readonly api = inject(FeatureFlagService);
  private readonly toast = inject(ToastService);

  flags: FeatureFlagResponse[] = [];
  loading = true;
  errorMessage: string | null = null;

  get subtitle(): string {
    const count = this.flags.length;
    return `${count} ${count === 1 ? 'feature flag' : 'feature flags'} neste projeto.`;
  }

  ngOnInit(): void {
    this.loadFlags();
  }

  loadFlags(): void {
    this.loading = true;
    this.errorMessage = null;

    this.api.listar().subscribe({
      next: (flags) => {
        this.flags = flags;
        this.loading = false;
      },
      error: (err: Error) => {
        this.loading = false;
        this.errorMessage = err.message;
        this.toast.show(err.message);
      },
    });
  }

  formatVipCount(count: number): string {
    if (count === 0) {
      return 'Nenhum VIP';
    }
    return count === 1 ? '1 VIP' : `${count} VIPs`;
  }

  trackByChave(_index: number, flag: FeatureFlagResponse): string {
    return flag.chave;
  }
}

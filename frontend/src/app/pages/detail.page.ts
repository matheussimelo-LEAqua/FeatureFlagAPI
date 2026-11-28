import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { RolloutSliderComponent } from '../components/rollout-slider.component';
import { ToastService } from '../components/toast.component';
import { FeatureFlagRequest, FeatureFlagResponse } from '../models/feature-flag.models';
import { FeatureFlagService } from '../services/feature-flag.service';

@Component({
  selector: 'app-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, RolloutSliderComponent],
  template: `
    <section class="page" *ngIf="loading">
      <a routerLink="/" class="back">← Voltar para flags</a>
      <div class="loading">Carregando flag...</div>
    </section>

    <section class="page" *ngIf="!loading && errorMessage">
      <a routerLink="/" class="back">← Voltar para flags</a>
      <div class="empty card">
        <div class="empty-icon" aria-hidden="true">!</div>
        <h2>Não foi possível carregar a flag</h2>
        <p>{{ errorMessage }}</p>
        <a routerLink="/" class="button primary">Voltar para Minhas Flags</a>
      </div>
    </section>

    <section class="page" *ngIf="!loading && flag as current">
      <a routerLink="/" class="back">← Voltar para flags</a>

      <div class="detail-heading">
        <div>
          <h1><code>{{ current.chave }}</code></h1>
          <p *ngIf="current.descricao">{{ current.descricao }}</p>
        </div>
      </div>

      <div class="detail-grid">
        <div class="card panel">
          <div class="section-title">
            <h2>Rollout</h2>
            <strong>{{ draft.percentualRollout }}%</strong>
          </div>
          <app-rollout-slider
            [value]="draft.percentualRollout"
            (changed)="draft.percentualRollout = $event"
          />
        </div>

        <div class="card panel status-panel">
          <h2>Status da flag</h2>
          <div class="switch-row">
            <span>
              <strong>
                <i class="status-dot" [class.on]="draft.ativa"></i>{{ draft.ativa ? 'Ativa' : 'Inativa' }}
              </strong>
              <small>{{ draft.ativa ? 'Disponível para avaliação' : 'Desativada' }}</small>
            </span>
            <button
              type="button"
              role="switch"
              class="switch"
              [class.on]="draft.ativa"
              [disabled]="toggling"
              [attr.aria-checked]="draft.ativa"
              aria-label="Alternar status da flag"
              (click)="toggle()"
            >
              <span></span>
            </button>
          </div>
          <footer class="saved-summary">
            Salva: {{ current.ativa ? 'Ativa' : 'Inativa' }} · {{ current.percentualRollout }}%
          </footer>
        </div>
      </div>

      <div class="stack">
        <div class="card panel">
          <h2>Descrição</h2>
          <input
            name="descricao"
            [(ngModel)]="draft.descricao"
            maxlength="150"
            placeholder="Descrição opcional (até 150 caracteres)"
          />
        </div>

        <div class="card panel">
          <h2>Usuários VIP</h2>
          <p class="hint">Estes usuários recebem a flag, independentemente do rollout.</p>

          <div class="vip-entry">
            <input
              #vipInput
              maxlength="150"
              placeholder="usuario-123"
              (keydown.enter)="$event.preventDefault(); addVip(vipInput)"
            />
            <button type="button" class="button outline" (click)="addVip(vipInput)">
              Adicionar
            </button>
          </div>

          <div class="chips">
            <span class="chip" *ngFor="let vip of draft.usuariosVip">
              {{ vip }}
              <button
                type="button"
                [attr.aria-label]="'Remover ' + vip"
                (click)="removeVip(vip)"
              >
                ×
              </button>
            </span>
            <span class="hint" *ngIf="!draft.usuariosVip.length">Nenhum VIP nesta flag.</span>
          </div>
        </div>
      </div>

      <div class="actions">
        <button
          type="button"
          class="button primary"
          (click)="save()"
          [disabled]="saving || deleting"
        >
          {{ saving ? 'Salvando...' : 'Salvar alterações' }}
        </button>
        <a class="button outline" [routerLink]="['/historico', current.chave]">
          Ver histórico desta flag
        </a>
        <button
          type="button"
          class="button danger"
          (click)="remove()"
          [disabled]="saving || deleting"
        >
          {{ deleting ? 'Excluindo...' : 'Excluir flag' }}
        </button>
      </div>
    </section>
  `,
})
export class DetailPage implements OnInit {
  private readonly api = inject(FeatureFlagService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);

  flag: FeatureFlagResponse | null = null;
  draft: FeatureFlagRequest = {
    chave: '',
    ativa: false,
    percentualRollout: 0,
    usuariosVip: [],
    descricao: null,
  };
  loading = true;
  saving = false;
  toggling = false;
  deleting = false;
  errorMessage: string | null = null;

  ngOnInit(): void {
    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const chave = params.get('chave') ?? '';
        this.loadFlag(chave);
      });
  }

  toggle(): void {
    if (!this.flag || this.toggling) {
      return;
    }

    const ativa = !this.draft.ativa;
    this.toggling = true;

    this.api.alterarAtivacao(this.flag.chave, { ativa }).subscribe({
      next: (updated) => {
        this.flag = updated;
        this.draft.ativa = updated.ativa;
        this.toggling = false;
        this.toast.show(updated.ativa ? 'Flag ativada.' : 'Flag desativada.');
      },
      error: (err: Error) => {
        this.toggling = false;
        this.toast.show(err.message);
      },
    });
  }

  save(): void {
    if (!this.flag || this.saving) {
      return;
    }

    this.saving = true;
    const payload: FeatureFlagRequest = {
      chave: this.flag.chave,
      ativa: this.draft.ativa,
      percentualRollout: this.draft.percentualRollout,
      usuariosVip: [...this.draft.usuariosVip],
      descricao: this.normalizeDescription(this.draft.descricao),
    };

    this.api.atualizar(this.flag.chave, payload).subscribe({
      next: (updated) => {
        this.flag = updated;
        this.syncDraft(updated);
        this.saving = false;
        this.toast.show('Alterações salvas com sucesso.');
      },
      error: (err: Error) => {
        this.saving = false;
        this.toast.show(err.message);
      },
    });
  }

  addVip(input: HTMLInputElement): void {
    const value = input.value.trim();
    if (!value) {
      input.value = '';
      return;
    }
    if (value.length > 150) {
      this.toast.show('O ID do usuário VIP deve ter no máximo 150 caracteres.');
      return;
    }
    if (!this.draft.usuariosVip.includes(value)) {
      this.draft.usuariosVip = [...this.draft.usuariosVip, value];
    }
    input.value = '';
  }

  removeVip(vip: string): void {
    this.draft.usuariosVip = this.draft.usuariosVip.filter((item) => item !== vip);
  }

  remove(): void {
    if (!this.flag || this.deleting || !confirm(`Excluir a flag "${this.flag.chave}"?`)) {
      return;
    }

    const chave = this.flag.chave;
    this.deleting = true;

    this.api.remover(chave).subscribe({
      next: () => {
        this.toast.show(`Flag "${chave}" excluída.`);
        void this.router.navigate(['/']);
      },
      error: (err: Error) => {
        this.deleting = false;
        this.toast.show(err.message);
      },
    });
  }

  private loadFlag(chave: string): void {
    this.loading = true;
    this.errorMessage = null;
    this.flag = null;

    if (!chave) {
      this.loading = false;
      this.errorMessage = 'Chave da feature flag não informada.';
      return;
    }

    this.api.buscar(chave).subscribe({
      next: (flag) => {
        this.flag = flag;
        this.syncDraft(flag);
        this.loading = false;
      },
      error: (err: Error) => {
        this.loading = false;
        this.errorMessage = err.message;
        this.toast.show(err.message);
      },
    });
  }

  private syncDraft(flag: FeatureFlagResponse): void {
    this.draft = {
      chave: flag.chave,
      ativa: flag.ativa,
      percentualRollout: flag.percentualRollout,
      usuariosVip: [...flag.usuariosVip],
      descricao: flag.descricao,
    };
  }

  private normalizeDescription(descricao: string | null): string | null {
    const trimmed = descricao?.trim() ?? '';
    return trimmed.length > 0 ? trimmed : null;
  }
}

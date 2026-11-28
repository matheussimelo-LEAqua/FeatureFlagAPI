import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { RolloutSliderComponent } from '../components/rollout-slider.component';
import { ToastService } from '../components/toast.component';
import { FeatureFlagRequest } from '../models/feature-flag.models';
import { FeatureFlagService } from '../services/feature-flag.service';

@Component({
  selector: 'app-new-flag',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, RolloutSliderComponent],
  template: `
    <section class="page narrow-page">
      <div class="page-heading">
        <div>
          <h1>Nova Feature Flag</h1>
          <p>Defina a chave, o estado inicial e o público-alvo.</p>
        </div>
      </div>

      <form #form="ngForm" (ngSubmit)="save(form)" novalidate>
        <div class="form-grid">
          <div class="stack">
            <div class="card panel">
              <h2>Identificação</h2>

              <label>
                Chave da flag
                <input
                  #chaveCtrl="ngModel"
                  class="mono-input"
                  name="chave"
                  [(ngModel)]="model.chave"
                  required
                  maxlength="100"
                  pattern="^[a-z0-9-]+$"
                  placeholder="novo-checkout-pix"
                />
                <small *ngIf="!chaveCtrl.invalid || (!chaveCtrl.dirty && !chaveCtrl.touched)">
                  Apenas letras minúsculas, números e hífens.
                </small>
                <small class="field-error" *ngIf="chaveCtrl.invalid && (chaveCtrl.dirty || chaveCtrl.touched)">
                  Use apenas letras minúsculas, números e hífens (sem espaços).
                </small>
              </label>

              <label>
                Descrição (opcional)
                <input
                  name="descricao"
                  [(ngModel)]="model.descricao"
                  maxlength="150"
                  placeholder="Descreva o objetivo desta flag"
                />
              </label>
            </div>

            <div class="card panel">
              <div class="section-title">
                <h2>Rollout inicial</h2>
                <strong>{{ model.percentualRollout }}%</strong>
              </div>
              <app-rollout-slider
                [value]="model.percentualRollout"
                (changed)="model.percentualRollout = $event"
              />
            </div>
          </div>

          <div class="stack">
            <div class="card panel">
              <h2>Estado inicial</h2>
              <div class="switch-row">
                <span>
                  <strong>
                    <i class="status-dot" [class.on]="model.ativa"></i>{{ model.ativa ? 'Ativa' : 'Inativa' }}
                  </strong>
                  <small>{{ model.ativa ? 'Disponível para avaliação' : 'Desativada' }}</small>
                </span>
                <button
                  type="button"
                  role="switch"
                  class="switch"
                  [class.on]="model.ativa"
                  [attr.aria-checked]="model.ativa"
                  aria-label="Definir estado inicial da flag"
                  (click)="model.ativa = !model.ativa"
                >
                  <span></span>
                </button>
              </div>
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

              <div class="chips" *ngIf="model.usuariosVip.length; else noVip">
                <span class="chip" *ngFor="let vip of model.usuariosVip">
                  {{ vip }}
                  <button
                    type="button"
                    [attr.aria-label]="'Remover ' + vip"
                    (click)="removeVip(vip)"
                  >
                    ×
                  </button>
                </span>
              </div>

              <ng-template #noVip>
                <p class="hint vip-empty">Nenhum VIP nesta flag.</p>
              </ng-template>
            </div>
          </div>
        </div>

        <div class="actions">
          <button
            type="submit"
            class="button primary"
            [disabled]="saving || form.invalid"
          >
            {{ saving ? 'Criando...' : 'Criar flag' }}
          </button>
          <a routerLink="/" class="button text">Cancelar</a>
        </div>
      </form>
    </section>
  `,
})
export class NewFlagPage {
  private readonly api = inject(FeatureFlagService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);

  model: FeatureFlagRequest = {
    chave: '',
    ativa: false,
    percentualRollout: 0,
    usuariosVip: [],
    descricao: null,
  };
  saving = false;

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
    if (!this.model.usuariosVip.includes(value)) {
      this.model.usuariosVip = [...this.model.usuariosVip, value];
    }
    input.value = '';
  }

  removeVip(vip: string): void {
    this.model.usuariosVip = this.model.usuariosVip.filter((item) => item !== vip);
  }

  save(form: NgForm): void {
    if (form.invalid || this.saving) {
      return;
    }

    this.saving = true;
    const payload: FeatureFlagRequest = {
      chave: this.model.chave.trim(),
      ativa: this.model.ativa,
      percentualRollout: this.model.percentualRollout,
      usuariosVip: [...this.model.usuariosVip],
      descricao: this.normalizeDescription(this.model.descricao),
    };

    this.api.criar(payload).subscribe({
      next: (flag) => {
        this.toast.show(`Flag "${flag.chave}" criada com sucesso.`);
        void this.router.navigate(['/flags', flag.chave]);
      },
      error: (err: Error) => {
        this.saving = false;
        this.toast.show(err.message);
      },
    });
  }

  private normalizeDescription(descricao: string | null): string | null {
    const trimmed = descricao?.trim() ?? '';
    return trimmed.length > 0 ? trimmed : null;
  }
}

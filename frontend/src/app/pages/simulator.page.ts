import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ToastService } from '../components/toast.component';
import {
  AvaliacaoResponse,
  FeatureFlagResponse,
  MotivoAvaliacao,
} from '../models/feature-flag.models';
import { FeatureFlagService } from '../services/feature-flag.service';

const REASON_MESSAGES: Record<MotivoAvaliacao, string> = {
  FLAG_DESATIVADA: 'A flag está desligada (kill switch ativo).',
  USUARIO_VIP: 'O usuário pertence à lista VIP e recebe acesso garantido.',
  ROLLOUT_ZERO: 'O rollout está configurado em 0%.',
  ROLLOUT_TOTAL: 'O rollout está configurado em 100%.',
  ROLLOUT_PERCENTUAL: 'O bucket determinístico do usuário está dentro do percentual de rollout.',
  FORA_DO_ROLLOUT: 'O bucket determinístico do usuário ficou fora do percentual de rollout.',
};

@Component({
  selector: 'app-simulator',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <section class="page simulator-page">
      <div class="page-heading">
        <div>
          <h1>Simulador de Avaliação</h1>
          <p>Teste como a flag é resolvida para um usuário específico.</p>
        </div>
      </div>

      <div class="card panel">
        <label>
          Feature flag
          <select [(ngModel)]="selected" [disabled]="loadingFlags || flags.length === 0">
            <option value="" disabled>
              {{
                loadingFlags
                  ? 'Carregando flags...'
                  : flags.length === 0
                    ? 'Nenhuma flag disponível'
                    : 'Selecione uma flag'
              }}
            </option>
            <option *ngFor="let flag of flags" [value]="flag.chave">{{ flag.chave }}</option>
          </select>
        </label>

        <label>
          ID do usuário
          <input
            class="mono-input"
            [(ngModel)]="usuarioId"
            placeholder="usuario-123"
            (keydown.enter)="$event.preventDefault(); evaluate()"
          />
        </label>

        <button
          type="button"
          class="button primary wide"
          (click)="evaluate()"
          [disabled]="!selected || !usuarioId.trim() || loading"
        >
          {{ loading ? 'Avaliando...' : 'Avaliar' }}
        </button>
      </div>

      <div class="card panel result" *ngIf="result as answer">
        <div class="result-head">
          <strong>
            <i class="status-dot" [class.on]="answer.habilitada"></i>
            {{ answer.habilitada ? 'Habilitada' : 'Desabilitada' }}
          </strong>
          <code>{{ answer.chave }}</code>
        </div>

        <div class="result-block">
          <small>MOTIVO</small>
          <strong class="mono">{{ answer.motivo }}</strong>
          <p>{{ reason(answer.motivo) }}</p>
        </div>

        <div class="result-block">
          <small>BUCKET</small>
          <strong class="bucket">
            {{ answer.bucket === null || answer.bucket === undefined ? '—' : answer.bucket }}
            <span *ngIf="answer.bucket !== null && answer.bucket !== undefined">/ 99</span>
          </strong>
        </div>
      </div>
    </section>
  `,
})
export class SimulatorPage implements OnInit {
  private readonly api = inject(FeatureFlagService);
  private readonly toast = inject(ToastService);

  flags: FeatureFlagResponse[] = [];
  selected = '';
  usuarioId = '';
  result: AvaliacaoResponse | null = null;
  loadingFlags = true;
  loading = false;

  ngOnInit(): void {
    this.api.listar().subscribe({
      next: (flags) => {
        this.flags = flags;
        this.loadingFlags = false;
      },
      error: (err: Error) => {
        this.loadingFlags = false;
        this.toast.show(err.message);
      },
    });
  }

  evaluate(): void {
    const trimmedUser = this.usuarioId.trim();
    if (!this.selected || !trimmedUser || this.loading) {
      return;
    }

    this.loading = true;
    this.api.avaliar(this.selected, trimmedUser).subscribe({
      next: (response) => {
        this.result = response;
        this.loading = false;
      },
      error: (err: Error) => {
        this.result = null;
        this.loading = false;
        this.toast.show(err.message);
      },
    });
  }

  reason(motivo: MotivoAvaliacao): string {
    return REASON_MESSAGES[motivo];
  }
}

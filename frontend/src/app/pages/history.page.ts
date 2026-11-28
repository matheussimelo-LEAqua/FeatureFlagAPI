import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { StateComponent, StateSnapshot } from '../components/state.component';
import { ToastService } from '../components/toast.component';
import {
  FeatureFlagResponse,
  HistoricoAlteracaoResponse,
} from '../models/feature-flag.models';
import { FeatureFlagService } from '../services/feature-flag.service';

interface HistoryEntryView {
  id: string;
  criadoEm: string;
  isCreation: boolean;
  before: StateSnapshot | null;
  after: StateSnapshot | null;
  summary: string;
  open: boolean;
}

@Component({
  selector: 'app-history',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, StateComponent],
  template: `
    <section class="page">
      <a routerLink="/" class="back">← Voltar para flags</a>

      <div class="page-heading">
        <div>
          <h1>Histórico de Alterações</h1>
          <p>Linha do tempo de todas as mudanças nas flags.</p>
        </div>

        <div class="history-filter" *ngIf="routeChave; else flagSelector">
          <span class="flag-pill">
            <code>{{ routeChave }}</code>
          </span>
          <a routerLink="/historico" class="button text pill-switch">Trocar flag</a>
        </div>

        <ng-template #flagSelector>
          <select
            class="history-select"
            aria-label="Selecionar feature flag"
            [ngModel]="selected"
            (ngModelChange)="select($event)"
            [disabled]="loadingFlags"
          >
            <option value="">
              {{ loadingFlags ? 'Carregando flags...' : 'Selecione uma flag' }}
            </option>
            <option *ngFor="let flag of flags" [value]="flag.chave">{{ flag.chave }}</option>
          </select>
        </ng-template>
      </div>

      <div class="loading" *ngIf="loading">Carregando histórico...</div>

      <div class="empty card" *ngIf="!loading && errorMessage">
        <div class="empty-icon" aria-hidden="true">!</div>
        <h2>Não foi possível carregar o histórico</h2>
        <p>{{ errorMessage }}</p>
      </div>

      <div class="empty card" *ngIf="!loading && !errorMessage && !selected">
        Selecione uma flag para consultar sua linha do tempo.
      </div>

      <div class="timeline" *ngIf="!loading && !errorMessage && selected">
        <article class="timeline-item" *ngFor="let item of history; trackBy: trackById">
          <div class="timeline-marker"></div>

          <div class="card history-card">
            <div class="history-head">
              <div>
                <strong>{{ item.summary }}</strong>
                <code>{{ selected }}</code>
              </div>
              <time>{{ item.criadoEm | date: 'dd/MM/yyyy, HH:mm' }}</time>
            </div>

            <button type="button" class="detail-toggle" (click)="item.open = !item.open">
              {{ item.open ? 'Ocultar detalhes' : 'Ver Antes / Depois' }}
            </button>

            <div class="before-after" *ngIf="item.open">
              <div class="state-block">
                <small>ANTES</small>
                <span class="badge" *ngIf="item.isCreation">Criação da flag</span>
                <app-state *ngIf="!item.isCreation && item.before" [state]="item.before" />
                <span class="badge" *ngIf="!item.isCreation && !item.before">
                  Estado indisponível
                </span>
              </div>

              <div class="state-block">
                <small>DEPOIS</small>
                <app-state *ngIf="item.after" [state]="item.after" />
                <span class="badge" *ngIf="!item.after">Estado indisponível</span>
              </div>
            </div>
          </div>
        </article>

        <div class="empty card" *ngIf="history.length === 0">
          Nenhuma alteração encontrada.
        </div>
      </div>
    </section>
  `,
})
export class HistoryPage implements OnInit {
  private readonly api = inject(FeatureFlagService);
  private readonly route = inject(ActivatedRoute);
  private readonly toast = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);

  flags: FeatureFlagResponse[] = [];
  history: HistoryEntryView[] = [];
  routeChave: string | null = null;
  selected = '';
  loadingFlags = true;
  loading = false;
  errorMessage: string | null = null;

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

    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const key = params.get('chave');
        this.routeChave = key;
        if (key) {
          this.select(key);
        } else {
          this.selected = '';
          this.history = [];
          this.errorMessage = null;
        }
      });
  }

  select(key: string): void {
    this.selected = key;
    this.history = [];
    this.errorMessage = null;

    if (!key) {
      this.loading = false;
      return;
    }

    this.loading = true;
    this.api.historico(key).subscribe({
      next: (items) => {
        this.history = items.map((item) => this.toEntryView(item));
        this.loading = false;
      },
      error: (err: Error) => {
        this.loading = false;
        this.errorMessage = err.message;
        this.toast.show(err.message);
      },
    });
  }

  trackById(_index: number, item: HistoryEntryView): string {
    return item.id;
  }

  private toEntryView(item: HistoricoAlteracaoResponse): HistoryEntryView {
    const isCreation = item.estadoAntes === null;
    const before = isCreation ? null : this.parseSnapshot(item.estadoAntes);
    const after = this.parseSnapshot(item.estadoDepois);

    return {
      id: item.id,
      criadoEm: item.criadoEm,
      isCreation,
      before,
      after,
      summary: this.buildSummary(isCreation, before, after),
      open: false,
    };
  }

  private parseSnapshot(value: string | null): StateSnapshot | null {
    if (!value) {
      return null;
    }
    try {
      const parsed: unknown = JSON.parse(value);
      if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
        return parsed as StateSnapshot;
      }
      return null;
    } catch {
      return null;
    }
  }

  private buildSummary(
    isCreation: boolean,
    before: StateSnapshot | null,
    after: StateSnapshot | null,
  ): string {
    if (isCreation) {
      return 'Flag criada';
    }
    if (!before || !after) {
      return 'Alteração registrada';
    }

    const changes: string[] = [];

    if (typeof before.ativa === 'boolean' && typeof after.ativa === 'boolean' && before.ativa !== after.ativa) {
      changes.push(after.ativa ? 'Flag ativada' : 'Flag desativada');
    }

    if (
      typeof before.percentualRollout === 'number' &&
      typeof after.percentualRollout === 'number' &&
      before.percentualRollout !== after.percentualRollout
    ) {
      changes.push(`Rollout alterado para ${after.percentualRollout}%`);
    }

    if ((before.descricao ?? null) !== (after.descricao ?? null)) {
      changes.push('Descrição atualizada');
    }

    if (!this.sameStringList(before.usuariosVip, after.usuariosVip)) {
      changes.push('Usuários VIP atualizados');
    }

    if (changes.length === 1) {
      return changes[0];
    }
    if (changes.length > 1) {
      return 'Configuração atualizada';
    }
    return 'Alteração registrada';
  }

  private sameStringList(a?: string[], b?: string[]): boolean {
    const listA = Array.isArray(a) ? [...a].sort() : [];
    const listB = Array.isArray(b) ? [...b].sort() : [];
    if (listA.length !== listB.length) {
      return false;
    }
    return listA.every((value, index) => value === listB[index]);
  }
}

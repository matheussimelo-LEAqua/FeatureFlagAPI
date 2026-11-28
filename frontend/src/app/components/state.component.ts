import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

export interface StateSnapshot {
  chave?: string;
  ativa?: boolean;
  percentualRollout?: number;
  descricao?: string | null;
  usuariosVip?: string[];
}

@Component({
  selector: 'app-state',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="state-lines">
      <span>
        Status
        <b>{{ statusLabel }}</b>
      </span>
      <span>
        Rollout
        <b>{{ rolloutLabel }}</b>
      </span>
      <span>
        Descrição
        <b>{{ descriptionLabel }}</b>
      </span>
      <div class="state-vips">
        <span>VIPs</span>
        <div class="chips" *ngIf="vipList.length; else noVips">
          <span class="chip" *ngFor="let vip of vipList">{{ vip }}</span>
        </div>
        <ng-template #noVips>
          <b>Nenhum VIP</b>
        </ng-template>
      </div>
    </div>
  `,
})
export class StateComponent {
  @Input({ required: true }) state!: StateSnapshot;

  get statusLabel(): string {
    if (typeof this.state.ativa !== 'boolean') {
      return '—';
    }
    return this.state.ativa ? 'Ativa' : 'Inativa';
  }

  get rolloutLabel(): string {
    if (typeof this.state.percentualRollout !== 'number') {
      return '—';
    }
    return `${this.state.percentualRollout}%`;
  }

  get descriptionLabel(): string {
    if (typeof this.state.descricao !== 'string' || this.state.descricao.trim().length === 0) {
      return '—';
    }
    return this.state.descricao;
  }

  get vipList(): string[] {
    if (!Array.isArray(this.state.usuariosVip)) {
      return [];
    }
    return this.state.usuariosVip.filter((item): item is string => typeof item === 'string');
  }
}

import { Component, EventEmitter, HostListener, Input, Output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-drawer',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <div class="drawer-overlay" [class.visible]="open" (click)="closed.emit()"></div>

    <aside class="drawer" [class.open]="open" [attr.aria-hidden]="!open">
      <div class="drawer-head">
        <span class="flag-icon" aria-hidden="true">⚑</span>
        <span>FlagControl</span>
        <button
          type="button"
          class="close-button"
          aria-label="Fechar menu"
          (click)="closed.emit()"
        >
          ×
        </button>
      </div>

      <nav aria-label="Navegação principal">
        <a
          routerLink="/"
          routerLinkActive="active"
          [routerLinkActiveOptions]="{ exact: true }"
          (click)="closed.emit()"
        >
          Minhas Flags
        </a>
        <a routerLink="/nova" routerLinkActive="active" (click)="closed.emit()">
          Nova Feature Flag
        </a>
        <a routerLink="/simulador" routerLinkActive="active" (click)="closed.emit()">
          Simulador de Avaliação
        </a>
        <a routerLink="/historico" routerLinkActive="active" (click)="closed.emit()">
          Histórico de Alterações
        </a>
      </nav>
    </aside>
  `,
})
export class DrawerComponent {
  @Input() open = false;
  @Output() closed = new EventEmitter<void>();

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open) {
      this.closed.emit();
    }
  }
}

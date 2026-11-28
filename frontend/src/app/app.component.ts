import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { DrawerComponent } from './components/drawer.component';
import { ToastComponent } from './components/toast.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, DrawerComponent, ToastComponent],
  template: `
    <app-drawer [open]="drawerOpen" (closed)="drawerOpen = false"></app-drawer>

    <header class="topbar">
      <button
        type="button"
        class="icon-button"
        aria-label="Abrir menu"
        [attr.aria-expanded]="drawerOpen"
        (click)="drawerOpen = true"
      >
        <span></span>
        <span></span>
        <span></span>
      </button>
      <a routerLink="/" class="brand">
        <span class="flag-icon" aria-hidden="true">⚑</span>
        <span>FlagControl</span>
      </a>
    </header>

    <main>
      <router-outlet />
    </main>

    <app-toast />
  `,
})
export class AppComponent {
  drawerOpen = false;
}

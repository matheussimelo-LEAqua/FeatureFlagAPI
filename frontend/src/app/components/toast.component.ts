import { AsyncPipe } from '@angular/common';
import { Component, Injectable, inject } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly state = new BehaviorSubject<string | null>(null);
  private timerId: ReturnType<typeof setTimeout> | null = null;
  readonly message$ = this.state.asObservable();

  show(message: string): void {
    if (this.timerId !== null) {
      clearTimeout(this.timerId);
    }
    this.state.next(message);
    this.timerId = setTimeout(() => {
      this.state.next(null);
      this.timerId = null;
    }, 4500);
  }
}

@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [AsyncPipe],
  template: `
    <div
      class="toast"
      role="status"
      aria-live="polite"
      [class.visible]="message$ | async"
    >
      {{ message$ | async }}
    </div>
  `,
})
export class ToastComponent {
  private readonly service = inject(ToastService);
  readonly message$ = this.service.message$;
}

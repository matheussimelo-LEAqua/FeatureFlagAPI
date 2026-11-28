import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-rollout-slider',
  standalone: true,
  template: `
    <div class="slider-wrap">
      <div class="slider-track">
        <div class="slider-fill" [style.width.%]="clampedValue"></div>
        <input
          class="slider-input"
          aria-label="Percentual de rollout"
          type="range"
          min="0"
          max="100"
          step="1"
          [value]="clampedValue"
          (input)="onInput($event)"
        />
      </div>

      <div class="slider-labels">
        <span>0%</span>
        <span>Arraste ou clique para ajustar</span>
        <span>100%</span>
      </div>
    </div>
  `,
})
export class RolloutSliderComponent {
  @Input() value = 0;
  @Output() changed = new EventEmitter<number>();

  get clampedValue(): number {
    const numeric = Number.isFinite(this.value) ? Math.round(this.value) : 0;
    return Math.min(100, Math.max(0, numeric));
  }

  onInput(event: Event): void {
    const input = event.target as HTMLInputElement | null;
    if (!input) {
      return;
    }
    const parsed = Number.parseInt(input.value, 10);
    if (!Number.isNaN(parsed)) {
      this.changed.emit(Math.min(100, Math.max(0, parsed)));
    }
  }
}

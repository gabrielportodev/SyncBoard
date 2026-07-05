import { DOCUMENT } from '@angular/common';
import { inject, Injectable, signal } from '@angular/core';

export type ThemeMode = 'light' | 'dark';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  private readonly mode = signal<ThemeMode>('light');

  readonly currentMode = this.mode.asReadonly();

  setMode(mode: ThemeMode): void {
    this.mode.set(mode);
    this.document.documentElement.classList.toggle('theme-dark', mode === 'dark');
  }

  toggle(): void {
    this.setMode(this.mode() === 'dark' ? 'light' : 'dark');
  }
}

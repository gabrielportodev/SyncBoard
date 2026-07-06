import { Component, EventEmitter, Input, Output } from '@angular/core';

import { Card, CardPriority } from '@app/core/models/board.model';

@Component({
  selector: 'app-kanban-card',
  templateUrl: './kanban-card.html',
})
export class KanbanCard {
  @Input({ required: true }) card!: Card;
  @Output() editCard = new EventEmitter<Card>();
  @Output() deleteCard = new EventEmitter<Card>();

  protected priorityClass(priority: CardPriority): string {
    const classes: Record<CardPriority, string> = {
      LOW: 'border-border bg-surface',
      MEDIUM: 'border-border bg-surface',
      HIGH: 'border-warning/70 bg-surface',
      URGENT: 'border-danger/50 bg-surface',
    };

    return classes[priority];
  }

  protected assigneeInitials(name: string): string {
    return name
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part.charAt(0))
      .join('')
      .toUpperCase();
  }
}

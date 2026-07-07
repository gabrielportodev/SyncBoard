import { Component, EventEmitter, Input, Output } from '@angular/core';

import { Card } from '@app/core/models/board.model';

@Component({
  selector: 'app-kanban-card',
  templateUrl: './kanban-card.html',
})
export class KanbanCard {
  @Input({ required: true }) card!: Card;
  @Output() editCard = new EventEmitter<Card>();
  @Output() deleteCard = new EventEmitter<Card>();

  protected priorityColor(): string {
    return this.card.priority.color;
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

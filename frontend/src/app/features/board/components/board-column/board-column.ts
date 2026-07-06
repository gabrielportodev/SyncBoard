import { CdkDragDrop, DragDropModule } from '@angular/cdk/drag-drop';
import { Component, EventEmitter, Input, Output } from '@angular/core';

import { BoardColumn as BoardColumnModel, Card } from '@app/core/models/board.model';
import { KanbanCard } from '@app/features/board/components/kanban-card/kanban-card';

@Component({
  selector: 'app-board-column',
  imports: [DragDropModule, KanbanCard],
  templateUrl: './board-column.html',
})
export class BoardColumn {
  @Input({ required: true }) column!: BoardColumnModel;
  @Input({ required: true }) cards: Card[] = [];
  @Input({ required: true }) connectedDropLists: string[] = [];
  @Input() accentIndex = 0;
  @Input() canManageColumns = false;
  @Input() isCardDragDisabled = false;
  @Input() isColumnBusy = false;
  @Input() isQuickCardOpen = false;
  @Output() addCard = new EventEmitter<BoardColumnModel>();
  @Output() quickCreateCard = new EventEmitter<{ column: BoardColumnModel; title: string }>();
  @Output() renameColumn = new EventEmitter<{ column: BoardColumnModel; name: string }>();
  @Output() deleteColumn = new EventEmitter<BoardColumnModel>();
  @Output() editCard = new EventEmitter<Card>();
  @Output() deleteCard = new EventEmitter<Card>();
  @Output() cardDrop = new EventEmitter<CdkDragDrop<Card[]>>();

  protected dropListId(): string {
    return `column-${this.column.id}`;
  }

  protected accentClass(): string {
    const classes = ['bg-primary', 'bg-danger', 'bg-warning', 'bg-success'];

    return classes[this.accentIndex % classes.length];
  }

  protected submitQuickCard(title: string): void {
    const trimmedTitle = title.trim();

    if (!trimmedTitle) {
      return;
    }

    this.quickCreateCard.emit({ column: this.column, title: trimmedTitle });
  }

  protected submitColumnName(name: string): void {
    const trimmedName = name.trim();

    if (!trimmedName || trimmedName === this.column.name) {
      return;
    }

    this.renameColumn.emit({ column: this.column, name: trimmedName });
  }
}

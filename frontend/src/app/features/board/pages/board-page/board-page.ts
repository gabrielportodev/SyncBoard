import {
  CdkDragDrop,
  DragDropModule,
  moveItemInArray,
  transferArrayItem,
} from '@angular/cdk/drag-drop';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit, computed, debounced, effect, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription, finalize, forkJoin } from 'rxjs';

import {
  BoardColumn,
  Card,
  CreateBoardColumnRequest,
  CreateCardRequest,
  UpdateCardRequest,
} from '@app/core/models/board.model';
import { ProjectCardCategory, ProjectCardPriority } from '@app/core/models/card-option.model';
import { Project, ProjectMember } from '@app/core/models/project.model';
import { BoardColumnService } from '@app/core/services/board-column.service';
import { CardService } from '@app/core/services/card.service';
import { ProjectCardCategoryService } from '@app/core/services/project-card-category.service';
import { ProjectCardPriorityService } from '@app/core/services/project-card-priority.service';
import { ProjectMemberService } from '@app/core/services/project-member.service';
import { ProjectService } from '@app/core/services/project.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { canManageProject } from '@app/core/utils/project-permissions';
import { sortByPosition } from '@app/core/utils/sort-by-position';
import { BoardColumn as BoardColumnComponent } from '@app/features/board/components/board-column/board-column';
import { CardForm } from '@app/features/board/components/card-form/card-form';
import { ConfirmationModal } from '@app/shared/components/confirmation-modal/confirmation-modal';

type BoardDeleteTarget = { kind: 'column'; column: BoardColumn } | { kind: 'card'; card: Card };

@Component({
  selector: 'app-board-page',
  imports: [BoardColumnComponent, CardForm, DragDropModule, ConfirmationModal],
  templateUrl: './board-page.html',
})
export class BoardPage implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly projectService = inject(ProjectService);
  private readonly projectMemberService = inject(ProjectMemberService);
  private readonly boardColumnService = inject(BoardColumnService);
  private readonly cardService = inject(CardService);
  private readonly projectCardCategoryService = inject(ProjectCardCategoryService);
  private readonly projectCardPriorityService = inject(ProjectCardPriorityService);
  private queryParamSubscription: Subscription | null = null;

  protected readonly project = signal<Project | null>(null);
  protected readonly members = signal<ProjectMember[]>([]);
  protected readonly columns = signal<BoardColumn[]>([]);
  protected readonly cardsByColumn = signal<Record<string, Card[]>>({});
  protected readonly categories = signal<ProjectCardCategory[]>([]);
  protected readonly priorities = signal<ProjectCardPriority[]>([]);
  protected readonly activeCategories = computed(() =>
    this.categories().filter((category) => category.active),
  );
  protected readonly activePriorities = computed(() =>
    this.priorities().filter((priority) => priority.active),
  );
  protected readonly isLoading = signal(false);
  protected readonly isColumnSubmitting = signal(false);
  protected readonly isCardSubmitting = signal(false);
  protected readonly isReordering = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formErrorMessage = signal<string | null>(null);
  protected readonly notFound = signal(false);
  protected readonly forbidden = signal(false);
  protected readonly showColumnDraft = signal(false);
  protected readonly quickCardColumnId = signal<string | null>(null);
  protected readonly cardFormColumn = signal<BoardColumn | null>(null);
  protected readonly editingCard = signal<Card | null>(null);
  protected readonly deleteTarget = signal<BoardDeleteTarget | null>(null);
  protected readonly isDeleting = signal(false);
  protected readonly titleSearch = signal('');
  protected readonly titleFilter = signal('');
  private readonly debouncedTitleFilter = debounced(this.titleSearch, 350);
  protected readonly categoryFilter = signal('');
  protected readonly priorityFilter = signal('');
  protected readonly filterCount = computed(() => {
    return [
      this.titleFilter().trim(),
      this.categoryFilter(),
      this.priorityFilter(),
    ].filter(Boolean).length;
  });
  private readonly titleFilterEffect = effect(() => {
    if (!this.debouncedTitleFilter.hasValue()) {
      return;
    }

    const title = this.debouncedTitleFilter.value();

    if (title === this.titleFilter()) {
      return;
    }

    this.titleFilter.set(title);
    this.updateFilterParams({ title: title.trim() || null });
  });

  protected readonly projectId = this.route.snapshot.paramMap.get('projectId') ?? '';

  ngOnInit(): void {
    this.syncFiltersFromUrl();
    this.queryParamSubscription = this.route.queryParamMap.subscribe(() =>
      this.syncFiltersFromUrl(),
    );
    this.loadBoard();
  }

  ngOnDestroy(): void {
    this.queryParamSubscription?.unsubscribe();
  }

  protected loadBoard(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    this.formErrorMessage.set(null);
    this.notFound.set(false);
    this.forbidden.set(false);

    forkJoin({
      project: this.projectService.findById(this.projectId),
      members: this.projectMemberService.list(this.projectId),
      columns: this.boardColumnService.list(this.projectId),
      cards: this.cardService.listByProject(this.projectId),
      categories: this.projectCardCategoryService.list(this.projectId),
      priorities: this.projectCardPriorityService.list(this.projectId),
    })
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: ({ project, members, columns, cards, categories, priorities }) => {
          this.project.set(project);
          this.members.set(members);
          this.columns.set(sortByPosition(columns));
          this.cardsByColumn.set(this.groupCards(cards, columns));
          this.categories.set(sortByPosition(categories));
          this.priorities.set(sortByPosition(priorities));
        },
        error: (error: unknown) => {
          if (error instanceof HttpErrorResponse && error.status === 404) {
            this.notFound.set(true);
            return;
          }

          if (error instanceof HttpErrorResponse && error.status === 403) {
            this.forbidden.set(true);
            return;
          }

          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível carregar o board.'));
        },
      });
  }

  protected canManageColumns(project: Project): boolean {
    return canManageProject(project);
  }

  protected defaultPriority(): ProjectCardPriority | null {
    return (
      this.activePriorities().find((priority) => priority.defaultPriority) ??
      this.activePriorities()[0] ??
      null
    );
  }

  protected columnDropListIds(): string[] {
    return this.columns().map((column) => `column-${column.id}`);
  }

  protected cardsForColumn(columnId: string): Card[] {
    return this.filteredCards(this.allCardsForColumn(columnId));
  }

  protected updateTitleFilter(event: Event): void {
    const title = this.inputValue(event);

    this.titleSearch.set(title);
  }

  protected updateCategoryFilter(event: Event): void {
    const categoryId = this.inputValue(event);

    this.categoryFilter.set(categoryId);
    this.updateFilterParams({ categoryId: categoryId || null });
  }

  protected updatePriorityFilter(event: Event): void {
    const priorityId = this.inputValue(event);

    this.priorityFilter.set(priorityId);
    this.updateFilterParams({ priorityId: priorityId || null });
  }

  protected clearFilters(): void {
    this.titleSearch.set('');
    this.titleFilter.set('');
    this.categoryFilter.set('');
    this.priorityFilter.set('');
    this.updateFilterParams({ title: null, categoryId: null, priorityId: null });
  }

  protected startCreateColumn(): void {
    this.formErrorMessage.set(null);
    this.showColumnDraft.set(true);
  }

  protected cancelColumnForm(): void {
    this.showColumnDraft.set(false);
    this.formErrorMessage.set(null);
  }

  protected shouldShowColumnDraft(project: Project): boolean {
    return this.canManageColumns(project) && (this.columns().length < 3 || this.showColumnDraft());
  }

  protected saveColumn(request: CreateBoardColumnRequest): void {
    if (this.isColumnSubmitting()) {
      return;
    }

    this.isColumnSubmitting.set(true);
    this.formErrorMessage.set(null);

    this.boardColumnService
      .create(this.projectId, request)
      .pipe(finalize(() => this.isColumnSubmitting.set(false)))
      .subscribe({
        next: (savedColumn) => {
          this.columns.update((columns) => {
            return sortByPosition([...columns, savedColumn]);
          });
          this.cardsByColumn.update((cardsByColumn) => ({
            ...cardsByColumn,
            [savedColumn.id]: cardsByColumn[savedColumn.id] ?? [],
          }));
          this.cancelColumnForm();
        },
        error: (error: unknown) =>
          this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível salvar a coluna.')),
      });
  }

  protected saveInlineColumnName(name: string): void {
    const trimmedName = name.trim();

    if (!trimmedName || this.isColumnSubmitting()) {
      return;
    }

    this.saveColumn({ name: trimmedName });
  }

  protected renameColumn(payload: { column: BoardColumn; name: string }): void {
    if (this.isColumnSubmitting()) {
      return;
    }

    this.isColumnSubmitting.set(true);
    this.formErrorMessage.set(null);

    this.boardColumnService
      .update(this.projectId, payload.column.id, { name: payload.name })
      .pipe(finalize(() => this.isColumnSubmitting.set(false)))
      .subscribe({
        next: (savedColumn) => {
          this.columns.update((columns) =>
            sortByPosition(
              columns.map((item) => (item.id === savedColumn.id ? savedColumn : item)),
            ),
          );
        },
        error: (error: unknown) =>
          this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível renomear a coluna.')),
      });
  }

  protected deleteColumn(column: BoardColumn): void {
    if (this.allCardsForColumn(column.id).length > 0) {
      this.errorMessage.set('Não é possível excluir uma coluna com cards.');
      return;
    }

    this.deleteTarget.set({ kind: 'column', column });
  }

  protected deleteCard(card: Card): void {
    this.deleteTarget.set({ kind: 'card', card });
  }

  protected cancelDelete(): void {
    if (this.isDeleting()) {
      return;
    }

    this.deleteTarget.set(null);
  }

  protected confirmDelete(): void {
    const target = this.deleteTarget();

    if (!target || this.isDeleting()) {
      return;
    }

    if (target.kind === 'column') {
      this.confirmDeleteColumn(target.column);
      return;
    }

    this.confirmDeleteCard(target.card);
  }

  private confirmDeleteColumn(column: BoardColumn): void {
    this.isDeleting.set(true);
    this.errorMessage.set(null);

    this.boardColumnService
      .delete(this.projectId, column.id)
      .pipe(finalize(() => this.isDeleting.set(false)))
      .subscribe({
        next: () => {
          this.columns.update((columns) => columns.filter((item) => item.id !== column.id));
          this.cardsByColumn.update((cardsByColumn) => {
            const next = { ...cardsByColumn };
            delete next[column.id];
            return next;
          });
          this.deleteTarget.set(null);
        },
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível excluir a coluna.'));
          this.deleteTarget.set(null);
        },
      });
  }

  protected startCreateCard(column: BoardColumn): void {
    this.quickCardColumnId.update((columnId) => (columnId === column.id ? null : column.id));
    this.formErrorMessage.set(null);
  }

  protected startEditCard(card: Card): void {
    const column = this.columns().find((item) => item.id === card.columnId) ?? null;

    this.cardFormColumn.set(column);
    this.editingCard.set(card);
    this.formErrorMessage.set(null);
  }

  protected cancelCardForm(): void {
    this.cardFormColumn.set(null);
    this.editingCard.set(null);
    this.formErrorMessage.set(null);
  }

  protected saveCard(request: CreateCardRequest | UpdateCardRequest): void {
    if (this.isCardSubmitting()) {
      return;
    }

    const card = this.editingCard();
    const column = this.cardFormColumn();

    if (!column) {
      return;
    }

    const operation = card
      ? this.cardService.update(this.projectId, card.id, request as UpdateCardRequest)
      : this.cardService.create(this.projectId, column.id, request as CreateCardRequest);

    this.isCardSubmitting.set(true);
    this.formErrorMessage.set(null);

    operation.pipe(finalize(() => this.isCardSubmitting.set(false))).subscribe({
      next: (savedCard) => {
        this.upsertCard(savedCard, card?.columnId);
        this.cancelCardForm();
      },
      error: (error: unknown) =>
        this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível salvar o card.')),
    });
  }

  protected saveQuickCard(payload: { column: BoardColumn; title: string }): void {
    if (this.isCardSubmitting()) {
      return;
    }

    const request: CreateCardRequest = {
      title: payload.title,
      categoryId: null,
      priorityId: this.defaultPriority()?.id ?? null,
    };

    this.isCardSubmitting.set(true);
    this.formErrorMessage.set(null);

    this.cardService
      .create(this.projectId, payload.column.id, request)
      .pipe(finalize(() => this.isCardSubmitting.set(false)))
      .subscribe({
        next: (savedCard) => {
          this.upsertCard(savedCard);
          this.quickCardColumnId.set(null);
        },
        error: (error: unknown) =>
          this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível criar o card.')),
      });
  }

  private confirmDeleteCard(card: Card): void {
    this.isDeleting.set(true);
    this.errorMessage.set(null);

    this.cardService
      .delete(this.projectId, card.id)
      .pipe(finalize(() => this.isDeleting.set(false)))
      .subscribe({
        next: () => {
          this.removeCard(card);
          this.deleteTarget.set(null);
        },
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível excluir o card.'));
          this.deleteTarget.set(null);
        },
      });
  }

  protected deleteTitle(): string {
    const target = this.deleteTarget();

    return target?.kind === 'column' ? 'Excluir coluna' : 'Excluir card';
  }

  protected deleteDescription(): string {
    const target = this.deleteTarget();

    if (!target) {
      return '';
    }

    if (target.kind === 'column') {
      return `Tem certeza que deseja excluir a coluna "${target.column.name}"? Esta ação não pode ser desfeita.`;
    }

    return `Tem certeza que deseja excluir o card "${target.card.title}"? Esta ação não pode ser desfeita.`;
  }

  protected deleteConfirmLabel(): string {
    const target = this.deleteTarget();

    return target?.kind === 'column' ? 'Excluir coluna' : 'Excluir card';
  }

  protected dropColumn(event: CdkDragDrop<BoardColumn[]>): void {
    const project = this.project();

    if (
      !project ||
      !this.canManageColumns(project) ||
      this.isReordering() ||
      event.previousIndex === event.currentIndex
    ) {
      return;
    }

    const columns = [...this.columns()];
    moveItemInArray(columns, event.previousIndex, event.currentIndex);
    this.columns.set(columns);
    this.persistColumnOrder(columns);
  }

  protected dropCard(event: CdkDragDrop<Card[]>): void {
    if (this.isReordering()) {
      return;
    }

    const sourceColumnId = this.columnIdFromDropList(event.previousContainer.id);
    const targetColumnId = this.columnIdFromDropList(event.container.id);

    if (!sourceColumnId || !targetColumnId) {
      return;
    }

    const nextCardsByColumn = this.cloneCardsByColumn();
    const sourceCards = nextCardsByColumn[sourceColumnId] ?? [];
    const targetCards = nextCardsByColumn[targetColumnId] ?? [];

    if (sourceColumnId === targetColumnId) {
      if (event.previousIndex === event.currentIndex) {
        return;
      }

      moveItemInArray(sourceCards, event.previousIndex, event.currentIndex);
      this.cardsByColumn.set(nextCardsByColumn);
      this.persistCardOrder(targetColumnId, sourceCards);
      return;
    }

    transferArrayItem(sourceCards, targetCards, event.previousIndex, event.currentIndex);
    this.cardsByColumn.set(nextCardsByColumn);

    const movedCard = targetCards[event.currentIndex];
    this.persistCardMove(movedCard, targetColumnId, event.currentIndex + 1);
  }

  private persistColumnOrder(columns: BoardColumn[]): void {
    this.isReordering.set(true);
    this.errorMessage.set(null);

    this.boardColumnService
      .reorder(this.projectId, { columnIds: columns.map((column) => column.id) })
      .pipe(finalize(() => this.isReordering.set(false)))
      .subscribe({
        next: (reorderedColumns) => this.columns.set(sortByPosition(reorderedColumns)),
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível reordenar as colunas.'));
          this.loadBoard();
        },
      });
  }

  private persistCardOrder(columnId: string, cards: Card[]): void {
    this.isReordering.set(true);
    this.errorMessage.set(null);

    this.cardService
      .reorder(this.projectId, columnId, { cardIds: cards.map((card) => card.id) })
      .pipe(finalize(() => this.isReordering.set(false)))
      .subscribe({
        next: (reorderedCards) =>
          this.cardsByColumn.update((cardsByColumn) => ({
            ...cardsByColumn,
            [columnId]: sortByPosition(reorderedCards),
          })),
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível reordenar os cards.'));
          this.loadBoard();
        },
      });
  }

  private persistCardMove(card: Card, targetColumnId: string, targetPosition: number): void {
    this.isReordering.set(true);
    this.errorMessage.set(null);

    this.cardService
      .move(this.projectId, card.id, { targetColumnId, targetPosition })
      .pipe(finalize(() => this.isReordering.set(false)))
      .subscribe({
        next: (movedCard) => this.upsertCard(movedCard, card.columnId),
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível mover o card.'));
          this.loadBoard();
        },
      });
  }

  private upsertCard(card: Card, previousColumnId?: string): void {
    this.cardsByColumn.update((cardsByColumn) => {
      const next = this.cloneCardsByColumn(cardsByColumn);

      if (previousColumnId && previousColumnId !== card.columnId) {
        next[previousColumnId] = (next[previousColumnId] ?? []).filter(
          (item) => item.id !== card.id,
        );
      }

      const columnCards = (next[card.columnId] ?? []).filter((item) => item.id !== card.id);
      next[card.columnId] = sortByPosition([...columnCards, card]);

      return next;
    });
  }

  private removeCard(card: Card): void {
    this.cardsByColumn.update((cardsByColumn) => ({
      ...cardsByColumn,
      [card.columnId]: (cardsByColumn[card.columnId] ?? []).filter((item) => item.id !== card.id),
    }));
  }

  private allCardsForColumn(columnId: string): Card[] {
    return this.cardsByColumn()[columnId] ?? [];
  }

  private filteredCards(cards: Card[]): Card[] {
    const title = this.titleFilter().trim().toLowerCase();
    const categoryId = this.categoryFilter();
    const priorityId = this.priorityFilter();

    return cards.filter((card) => {
      const matchesTitle = !title || card.title.toLowerCase().includes(title);
      const matchesCategory = !categoryId || card.category?.id === categoryId;
      const matchesPriority = !priorityId || card.priority.id === priorityId;

      return matchesTitle && matchesCategory && matchesPriority;
    });
  }

  private groupCards(cards: Card[], columns: BoardColumn[]): Record<string, Card[]> {
    const grouped = Object.fromEntries(columns.map((column) => [column.id, [] as Card[]]));

    for (const card of cards) {
      grouped[card.columnId] = [...(grouped[card.columnId] ?? []), card];
    }

    for (const columnId of Object.keys(grouped)) {
      grouped[columnId] = sortByPosition(grouped[columnId]);
    }

    return grouped;
  }

  private cloneCardsByColumn(cardsByColumn = this.cardsByColumn()): Record<string, Card[]> {
    return Object.fromEntries(
      Object.entries(cardsByColumn).map(([columnId, cards]) => [columnId, [...cards]]),
    );
  }

  private columnIdFromDropList(dropListId: string): string | null {
    const prefix = 'column-';

    if (!dropListId.startsWith(prefix)) {
      return null;
    }

    return dropListId.slice(prefix.length);
  }

  private syncFiltersFromUrl(): void {
    const params = this.route.snapshot.queryParamMap;
    const title = params.get('title') ?? '';

    if (this.titleSearch() === this.titleFilter()) {
      this.titleSearch.set(title);
      this.titleFilter.set(title);
    }

    this.categoryFilter.set(params.get('categoryId') ?? '');
    this.priorityFilter.set(params.get('priorityId') ?? '');
  }

  private updateFilterParams(queryParams: {
    title?: string | null;
    categoryId?: string | null;
    priorityId?: string | null;
  }): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  private inputValue(event: Event): string {
    return event.target instanceof HTMLInputElement || event.target instanceof HTMLSelectElement
      ? event.target.value
      : '';
  }
}

import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';

import { ProjectCardCategory, ProjectCardPriority } from '@app/core/models/card-option.model';
import { ProjectCardCategoryService } from '@app/core/services/project-card-category.service';
import { ProjectCardPriorityService } from '@app/core/services/project-card-priority.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { sortByPosition } from '@app/core/utils/sort-by-position';

type CardOptionTab = 'categories' | 'priorities';

@Component({
  selector: 'app-card-options-manager',
  imports: [ReactiveFormsModule],
  templateUrl: './card-options-manager.html',
})
export class CardOptionsManager {
  private readonly formBuilder = inject(FormBuilder);
  private readonly categoryService = inject(ProjectCardCategoryService);
  private readonly priorityService = inject(ProjectCardPriorityService);

  @Input({ required: true }) projectId = '';
  @Input() categories: ProjectCardCategory[] = [];
  @Input() priorities: ProjectCardPriority[] = [];
  @Input() showCloseButton = false;
  @Output() categoriesChange = new EventEmitter<ProjectCardCategory[]>();
  @Output() prioritiesChange = new EventEmitter<ProjectCardPriority[]>();
  @Output() closeManager = new EventEmitter<void>();

  protected readonly activeTab = signal<CardOptionTab>('categories');
  protected readonly editingCategoryId = signal<string | null>(null);
  protected readonly editingPriorityId = signal<string | null>(null);
  protected readonly isSubmitting = signal(false);
  protected readonly isReordering = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly categoryForm = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(40)]],
    color: ['#64748b', [Validators.required, Validators.pattern(/^#[0-9a-fA-F]{6}$/)]],
  });

  protected readonly priorityForm = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(40)]],
    color: ['#eab308', [Validators.required, Validators.pattern(/^#[0-9a-fA-F]{6}$/)]],
    defaultPriority: [false],
  });

  protected selectTab(tab: CardOptionTab): void {
    this.activeTab.set(tab);
    this.errorMessage.set(null);
  }

  protected startEditCategory(category: ProjectCardCategory): void {
    this.editingCategoryId.set(category.id);
    this.categoryForm.reset({ name: category.name, color: category.color });
    this.errorMessage.set(null);
  }

  protected cancelCategoryEdit(): void {
    this.editingCategoryId.set(null);
    this.categoryForm.reset({ name: '', color: '#64748b' });
    this.errorMessage.set(null);
  }

  protected saveCategory(): void {
    if (this.categoryForm.invalid || this.isSubmitting()) {
      this.categoryForm.markAllAsTouched();
      return;
    }

    const value = this.categoryForm.getRawValue();
    const request = { name: value.name.trim(), color: value.color.trim().toLowerCase() };
    const categoryId = this.editingCategoryId();
    const operation = categoryId
      ? this.categoryService.update(this.projectId, categoryId, { ...request, active: true })
      : this.categoryService.create(this.projectId, request);

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    operation.pipe(finalize(() => this.isSubmitting.set(false))).subscribe({
      next: (category) => {
        this.categoriesChange.emit(sortByPosition(this.upsertCategory(category)));
        this.cancelCategoryEdit();
      },
      error: (error: unknown) =>
        this.errorMessage.set(apiErrorMessage(error, 'Não foi possível salvar a categoria.')),
    });
  }

  protected deleteCategory(category: ProjectCardCategory): void {
    if (this.isSubmitting() || !confirm(`Remover a categoria "${category.name}"?`)) {
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    this.categoryService
      .delete(this.projectId, category.id)
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: () => {
          this.categoriesChange.emit(this.categories.filter((item) => item.id !== category.id));
          if (this.editingCategoryId() === category.id) {
            this.cancelCategoryEdit();
          }
        },
        error: (error: unknown) =>
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível remover a categoria.')),
      });
  }

  protected moveCategory(category: ProjectCardCategory, direction: -1 | 1): void {
    const categories = sortByPosition(this.categories);
    const currentIndex = categories.findIndex((item) => item.id === category.id);
    const nextIndex = currentIndex + direction;

    if (
      currentIndex < 0 ||
      nextIndex < 0 ||
      nextIndex >= categories.length ||
      this.isReordering()
    ) {
      return;
    }

    const nextCategories = [...categories];
    [nextCategories[currentIndex], nextCategories[nextIndex]] = [
      nextCategories[nextIndex],
      nextCategories[currentIndex],
    ];

    this.isReordering.set(true);
    this.errorMessage.set(null);

    this.categoryService
      .reorder(this.projectId, { categoryIds: nextCategories.map((item) => item.id) })
      .pipe(finalize(() => this.isReordering.set(false)))
      .subscribe({
        next: (reorderedCategories) =>
          this.categoriesChange.emit(sortByPosition(reorderedCategories)),
        error: (error: unknown) =>
          this.errorMessage.set(
            apiErrorMessage(error, 'Não foi possível reordenar as categorias.'),
          ),
      });
  }

  protected startEditPriority(priority: ProjectCardPriority): void {
    this.editingPriorityId.set(priority.id);
    this.priorityForm.reset({
      name: priority.name,
      color: priority.color,
      defaultPriority: priority.defaultPriority,
    });
    this.errorMessage.set(null);
  }

  protected cancelPriorityEdit(): void {
    this.editingPriorityId.set(null);
    this.priorityForm.reset({ name: '', color: '#eab308', defaultPriority: false });
    this.errorMessage.set(null);
  }

  protected savePriority(): void {
    if (this.priorityForm.invalid || this.isSubmitting()) {
      this.priorityForm.markAllAsTouched();
      return;
    }

    const value = this.priorityForm.getRawValue();
    const request = {
      name: value.name.trim(),
      color: value.color.trim().toLowerCase(),
      defaultPriority: value.defaultPriority,
    };
    const priorityId = this.editingPriorityId();
    const operation = priorityId
      ? this.priorityService.update(this.projectId, priorityId, { ...request, active: true })
      : this.priorityService.create(this.projectId, request);

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    operation.pipe(finalize(() => this.isSubmitting.set(false))).subscribe({
      next: (priority) => {
        const priorities = priority.defaultPriority
          ? this.priorities.map((item) => ({ ...item, defaultPriority: item.id === priority.id }))
          : this.priorities;
        this.prioritiesChange.emit(sortByPosition(this.upsertPriority(priority, priorities)));
        this.cancelPriorityEdit();
      },
      error: (error: unknown) =>
        this.errorMessage.set(apiErrorMessage(error, 'Não foi possível salvar a prioridade.')),
    });
  }

  protected setDefaultPriority(priority: ProjectCardPriority): void {
    if (priority.defaultPriority || this.isSubmitting()) {
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    this.priorityService
      .update(this.projectId, priority.id, {
        name: priority.name,
        color: priority.color,
        defaultPriority: true,
        active: true,
      })
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: (savedPriority) => {
          const priorities = this.priorities.map((item) => ({
            ...item,
            defaultPriority: item.id === savedPriority.id,
          }));
          this.prioritiesChange.emit(
            sortByPosition(this.upsertPriority(savedPriority, priorities)),
          );
        },
        error: (error: unknown) =>
          this.errorMessage.set(
            apiErrorMessage(error, 'Não foi possível definir a prioridade padrão.'),
          ),
      });
  }

  protected deletePriority(priority: ProjectCardPriority): void {
    if (this.isSubmitting() || !confirm(`Remover a prioridade "${priority.name}"?`)) {
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    this.priorityService
      .delete(this.projectId, priority.id)
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: () => {
          this.prioritiesChange.emit(this.priorities.filter((item) => item.id !== priority.id));
          if (this.editingPriorityId() === priority.id) {
            this.cancelPriorityEdit();
          }
        },
        error: (error: unknown) =>
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível remover a prioridade.')),
      });
  }

  protected movePriority(priority: ProjectCardPriority, direction: -1 | 1): void {
    const priorities = sortByPosition(this.priorities);
    const currentIndex = priorities.findIndex((item) => item.id === priority.id);
    const nextIndex = currentIndex + direction;

    if (
      currentIndex < 0 ||
      nextIndex < 0 ||
      nextIndex >= priorities.length ||
      this.isReordering()
    ) {
      return;
    }

    const nextPriorities = [...priorities];
    [nextPriorities[currentIndex], nextPriorities[nextIndex]] = [
      nextPriorities[nextIndex],
      nextPriorities[currentIndex],
    ];

    this.isReordering.set(true);
    this.errorMessage.set(null);

    this.priorityService
      .reorder(this.projectId, { priorityIds: nextPriorities.map((item) => item.id) })
      .pipe(finalize(() => this.isReordering.set(false)))
      .subscribe({
        next: (reorderedPriorities) =>
          this.prioritiesChange.emit(sortByPosition(reorderedPriorities)),
        error: (error: unknown) =>
          this.errorMessage.set(
            apiErrorMessage(error, 'Não foi possível reordenar as prioridades.'),
          ),
      });
  }

  protected categoryNameError(): string | null {
    return this.nameError(this.categoryForm.controls.name, 'categoria');
  }

  protected categoryColorError(): string | null {
    return this.colorError(this.categoryForm.controls.color);
  }

  protected priorityNameError(): string | null {
    return this.nameError(this.priorityForm.controls.name, 'prioridade');
  }

  protected priorityColorError(): string | null {
    return this.colorError(this.priorityForm.controls.color);
  }

  protected categoryColorValue(): string {
    return this.colorValue(this.categoryForm.controls.color.value, '#64748b');
  }

  protected priorityColorValue(): string {
    return this.colorValue(this.priorityForm.controls.color.value, '#eab308');
  }

  protected updateCategoryColor(event: Event): void {
    this.categoryForm.controls.color.setValue(this.inputValue(event).toLowerCase());
    this.categoryForm.controls.color.markAsDirty();
  }

  protected updatePriorityColor(event: Event): void {
    this.priorityForm.controls.color.setValue(this.inputValue(event).toLowerCase());
    this.priorityForm.controls.color.markAsDirty();
  }

  private upsertCategory(category: ProjectCardCategory): ProjectCardCategory[] {
    return [...this.categories.filter((item) => item.id !== category.id), category];
  }

  private upsertPriority(
    priority: ProjectCardPriority,
    priorities = this.priorities,
  ): ProjectCardPriority[] {
    return [...priorities.filter((item) => item.id !== priority.id), priority];
  }

  private nameError(control: AbstractControl, field: string): string | null {
    if (!control.touched || control.valid) {
      return null;
    }

    if (control.hasError('required')) {
      return `Informe o nome da ${field}.`;
    }

    if (control.hasError('minlength')) {
      return 'O nome deve ter pelo menos 2 caracteres.';
    }

    return 'O nome deve ter no máximo 40 caracteres.';
  }

  private colorError(control: AbstractControl): string | null {
    if (!control.touched || control.valid) {
      return null;
    }

    if (control.hasError('required')) {
      return 'Informe a cor.';
    }

    return 'Use uma cor no formato #RRGGBB.';
  }

  private colorValue(value: string, fallback: string): string {
    return /^#[0-9a-fA-F]{6}$/.test(value) ? value : fallback;
  }

  private inputValue(event: Event): string {
    return event.target instanceof HTMLInputElement ? event.target.value : '';
  }
}

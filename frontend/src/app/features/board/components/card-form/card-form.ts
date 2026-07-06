import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  inject,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import {
  Card,
  CardCategory,
  CardPriority,
  CreateCardRequest,
  UpdateCardRequest,
} from '@app/core/models/board.model';
import { ProjectMember } from '@app/core/models/project.model';

@Component({
  selector: 'app-card-form',
  imports: [ReactiveFormsModule],
  templateUrl: './card-form.html',
})
export class CardForm implements OnChanges {
  private readonly formBuilder = inject(FormBuilder);

  @Input() card: Card | null = null;
  @Input() members: ProjectMember[] = [];
  @Input() isSubmitting = false;
  @Output() formSave = new EventEmitter<CreateCardRequest | UpdateCardRequest>();
  @Output() formCancel = new EventEmitter<void>();

  protected readonly priorities: { value: CardPriority; label: string }[] = [
    { value: 'LOW', label: 'Baixa' },
    { value: 'MEDIUM', label: 'Média' },
    { value: 'HIGH', label: 'Alta' },
    { value: 'URGENT', label: 'Urgente' },
  ];
  protected readonly categories: { value: CardCategory; label: string }[] = [
    { value: 'TASK', label: 'Tarefa' },
    { value: 'BUG', label: 'Bug' },
    { value: 'FEATURE', label: 'Funcionalidade' },
    { value: 'IMPROVEMENT', label: 'Melhoria' },
    { value: 'DOCUMENTATION', label: 'Documentação' },
  ];
  protected readonly form = this.formBuilder.nonNullable.group({
    title: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(160)]],
    description: ['', [Validators.maxLength(3000)]],
    assigneeId: [''],
    category: [''],
    priority: this.formBuilder.nonNullable.control<CardPriority>('MEDIUM', [Validators.required]),
    dueDate: [''],
  });

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['card']) {
      this.form.reset({
        title: this.card?.title ?? '',
        description: this.card?.description ?? '',
        assigneeId: this.card?.assignee?.id ?? '',
        category: this.card?.category ?? '',
        priority: this.card?.priority ?? 'MEDIUM',
        dueDate: this.card?.dueDate ?? '',
      });
    }
  }

  protected submit(): void {
    if (this.form.invalid || this.isSubmitting) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();

    this.formSave.emit({
      title: value.title.trim(),
      description: value.description.trim() || undefined,
      assigneeId: value.assigneeId || undefined,
      category: value.category ? (value.category as CardCategory) : null,
      priority: value.priority,
      dueDate: value.dueDate || undefined,
    });
  }

  protected titleError(): string | null {
    const control = this.form.controls.title;

    if (!control.touched || control.valid) {
      return null;
    }

    if (control.hasError('required')) {
      return 'Informe o título do card.';
    }

    if (control.hasError('minlength')) {
      return 'O título deve ter pelo menos 3 caracteres.';
    }

    return 'O título deve ter no máximo 160 caracteres.';
  }

  protected descriptionError(): string | null {
    const control = this.form.controls.description;

    if (!control.touched || control.valid) {
      return null;
    }

    return 'A descrição deve ter no máximo 3000 caracteres.';
  }
}

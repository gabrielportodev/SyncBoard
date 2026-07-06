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
  BoardColumn,
  CreateBoardColumnRequest,
  UpdateBoardColumnRequest,
} from '@app/core/models/board.model';

@Component({
  selector: 'app-board-column-form',
  imports: [ReactiveFormsModule],
  templateUrl: './board-column-form.html',
})
export class BoardColumnForm implements OnChanges {
  private readonly formBuilder = inject(FormBuilder);

  @Input() column: BoardColumn | null = null;
  @Input() isSubmitting = false;
  @Output() formSave = new EventEmitter<CreateBoardColumnRequest | UpdateBoardColumnRequest>();
  @Output() formCancel = new EventEmitter<void>();

  protected readonly form = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(80)]],
  });

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['column']) {
      this.form.reset({ name: this.column?.name ?? '' });
    }
  }

  protected submit(): void {
    if (this.form.invalid || this.isSubmitting) {
      this.form.markAllAsTouched();
      return;
    }

    this.formSave.emit({ name: this.form.getRawValue().name.trim() });
  }

  protected nameError(): string | null {
    const control = this.form.controls.name;

    if (!control.touched || control.valid) {
      return null;
    }

    if (control.hasError('required')) {
      return 'Informe o nome da coluna.';
    }

    if (control.hasError('minlength')) {
      return 'O nome deve ter pelo menos 2 caracteres.';
    }

    return 'O nome deve ter no máximo 80 caracteres.';
  }
}

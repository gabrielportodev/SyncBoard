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
  CreateProjectRequest,
  Project,
  UpdateProjectRequest,
} from '@app/core/models/project.model';

@Component({
  selector: 'app-project-form',
  imports: [ReactiveFormsModule],
  templateUrl: './project-form.html',
})
export class ProjectForm implements OnChanges {
  private readonly formBuilder = inject(FormBuilder);

  @Input() project: Project | null = null;
  @Input() isSubmitting = false;
  @Output() formSave = new EventEmitter<CreateProjectRequest | UpdateProjectRequest>();
  @Output() formCancel = new EventEmitter<void>();

  protected readonly form = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120)]],
    description: ['', [Validators.maxLength(1000)]],
  });

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['project']) {
      this.form.reset({
        name: this.project?.name ?? '',
        description: this.project?.description ?? '',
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
      name: value.name.trim(),
      description: value.description.trim() || undefined,
    });
  }

  protected nameError(): string | null {
    const control = this.form.controls.name;

    if (!control.touched || control.valid) {
      return null;
    }

    if (control.hasError('required')) {
      return 'Informe o nome do projeto.';
    }

    if (control.hasError('minlength')) {
      return 'O nome deve ter pelo menos 3 caracteres.';
    }

    return 'O nome deve ter no máximo 120 caracteres.';
  }

  protected descriptionError(): string | null {
    const control = this.form.controls.description;

    if (!control.touched || control.valid) {
      return null;
    }

    return 'A descrição deve ter no máximo 1000 caracteres.';
  }
}

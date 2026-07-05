import { Component, EventEmitter, Input, Output, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { AddProjectMemberRequest } from '@app/core/models/project.model';

@Component({
  selector: 'app-project-member-form',
  imports: [ReactiveFormsModule],
  templateUrl: './project-member-form.html',
})
export class ProjectMemberForm {
  private readonly formBuilder = inject(FormBuilder);

  @Input() isSubmitting = false;
  @Output() addMember = new EventEmitter<AddProjectMemberRequest>();

  protected readonly form = this.formBuilder.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    role: this.formBuilder.nonNullable.control<'ADMIN' | 'MEMBER'>('MEMBER', [Validators.required]),
  });

  reset(): void {
    this.form.reset({ email: '', role: 'MEMBER' });
  }

  protected submit(): void {
    if (this.form.invalid || this.isSubmitting) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    this.addMember.emit({
      email: value.email.trim(),
      role: value.role,
    });
  }

  protected emailError(): string | null {
    const control = this.form.controls.email;

    if (!control.touched || control.valid) {
      return null;
    }

    return 'Informe um e-mail válido.';
  }
}

import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { CreateProjectRequest, Project, ProjectRole, UpdateProjectRequest } from '@app/core/models/project.model';
import { ProjectService } from '@app/core/services/project.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { ProjectForm } from '@app/features/projects/components/project-form/project-form';

@Component({
  selector: 'app-project-detail-page',
  imports: [ProjectForm, RouterLink],
  templateUrl: './project-detail-page.html',
})
export class ProjectDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly projectService = inject(ProjectService);

  protected readonly project = signal<Project | null>(null);
  protected readonly isLoading = signal(false);
  protected readonly isSubmitting = signal(false);
  protected readonly showForm = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formErrorMessage = signal<string | null>(null);
  protected readonly notFound = signal(false);
  protected readonly forbidden = signal(false);

  protected readonly projectId = this.route.snapshot.paramMap.get('projectId') ?? '';

  ngOnInit(): void {
    this.loadProject();
  }

  protected loadProject(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    this.notFound.set(false);
    this.forbidden.set(false);

    this.projectService
      .findById(this.projectId)
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (project) => this.project.set(project),
        error: (error: unknown) => {
          if (error instanceof HttpErrorResponse && error.status === 404) {
            this.notFound.set(true);
            return;
          }

          if (error instanceof HttpErrorResponse && error.status === 403) {
            this.forbidden.set(true);
            return;
          }

          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível carregar o projeto.'));
        },
      });
  }

  protected saveProject(request: CreateProjectRequest | UpdateProjectRequest): void {
    if (this.isSubmitting()) {
      return;
    }

    this.isSubmitting.set(true);
    this.formErrorMessage.set(null);

    this.projectService
      .update(this.projectId, request)
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: (project) => {
          this.project.set(project);
          this.showForm.set(false);
        },
        error: (error: unknown) =>
          this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível salvar o projeto.')),
      });
  }

  protected deleteProject(project: Project): void {
    if (!window.confirm(`Excluir o projeto "${project.name}"?`)) {
      return;
    }

    this.projectService.delete(project.id).subscribe({
      next: () => void this.router.navigate(['/projects']),
      error: (error: unknown) =>
        this.errorMessage.set(apiErrorMessage(error, 'Não foi possível excluir o projeto.')),
    });
  }

  protected roleLabel(role: ProjectRole): string {
    const labels: Record<ProjectRole, string> = {
      OWNER: 'Dono',
      ADMIN: 'Administrador',
      MEMBER: 'Membro',
    };

    return labels[role];
  }

  protected canEdit(project: Project): boolean {
    return project.currentUserRole === 'OWNER' || project.currentUserRole === 'ADMIN';
  }

  protected canDelete(project: Project): boolean {
    return project.currentUserRole === 'OWNER';
  }
}

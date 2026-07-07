import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';

import {
  CreateProjectRequest,
  Project,
  UpdateProjectRequest,
} from '@app/core/models/project.model';
import { ProjectService } from '@app/core/services/project.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { ProjectForm } from '@app/features/projects/components/project-form/project-form';
import { ProjectListItem } from '@app/features/projects/components/project-list-item/project-list-item';
import { ConfirmationModal } from '@app/shared/components/confirmation-modal/confirmation-modal';

@Component({
  selector: 'app-project-list-page',
  imports: [ProjectForm, ProjectListItem, ConfirmationModal],
  templateUrl: './project-list-page.html',
})
export class ProjectListPage implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly router = inject(Router);

  protected readonly projects = signal<Project[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly isSubmitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formErrorMessage = signal<string | null>(null);
  protected readonly showForm = signal(false);
  protected readonly editingProject = signal<Project | null>(null);
  protected readonly projectPendingDeletion = signal<Project | null>(null);
  protected readonly isDeleting = signal(false);

  ngOnInit(): void {
    this.loadProjects();
  }

  protected loadProjects(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.projectService
      .list()
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: (projects) => this.projects.set(projects),
        error: (error: unknown) =>
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível carregar os projetos.')),
      });
  }

  protected startCreate(): void {
    this.editingProject.set(null);
    this.formErrorMessage.set(null);
    this.showForm.set(true);
  }

  protected startEdit(project: Project): void {
    this.editingProject.set(project);
    this.formErrorMessage.set(null);
    this.showForm.set(true);
  }

  protected cancelForm(): void {
    this.showForm.set(false);
    this.editingProject.set(null);
    this.formErrorMessage.set(null);
  }

  protected saveProject(request: CreateProjectRequest | UpdateProjectRequest): void {
    if (this.isSubmitting()) {
      return;
    }

    const project = this.editingProject();
    const operation = project
      ? this.projectService.update(project.id, request)
      : this.projectService.create(request);

    this.isSubmitting.set(true);
    this.formErrorMessage.set(null);

    operation.pipe(finalize(() => this.isSubmitting.set(false))).subscribe({
      next: (savedProject) => {
        this.projects.update((projects) => {
          if (!project) {
            return [savedProject, ...projects];
          }

          return projects.map((item) => (item.id === savedProject.id ? savedProject : item));
        });
        this.cancelForm();
      },
      error: (error: unknown) =>
        this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível salvar o projeto.')),
    });
  }

  protected deleteProject(project: Project): void {
    this.projectPendingDeletion.set(project);
  }

  protected cancelDeleteProject(): void {
    if (this.isDeleting()) {
      return;
    }

    this.projectPendingDeletion.set(null);
  }

  protected confirmDeleteProject(): void {
    const project = this.projectPendingDeletion();

    if (!project || this.isDeleting()) {
      return;
    }

    this.isDeleting.set(true);
    this.errorMessage.set(null);

    this.projectService
      .delete(project.id)
      .pipe(finalize(() => this.isDeleting.set(false)))
      .subscribe({
        next: () => {
          this.projects.update((projects) => projects.filter((item) => item.id !== project.id));
          this.projectPendingDeletion.set(null);
        },
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível excluir o projeto.'));
          this.projectPendingDeletion.set(null);
        },
      });
  }

  protected deleteProjectDescription(project: Project): string {
    return `Tem certeza que deseja excluir o projeto "${project.name}"? Todas as colunas, cards, opções e membros relacionados serão excluídos. Esta ação não pode ser desfeita.`;
  }

  protected openProject(project: Project): void {
    void this.router.navigate(['/projects', project.id]);
  }
}

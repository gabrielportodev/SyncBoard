import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';

import {
  AddProjectMemberRequest,
  CreateProjectRequest,
  ManageableProjectRole,
  Project,
  ProjectMember,
  ProjectRole,
  UpdateProjectRequest,
} from '@app/core/models/project.model';
import { AuthService } from '@app/core/services/auth.service';
import { ProjectMemberService } from '@app/core/services/project-member.service';
import { ProjectService } from '@app/core/services/project.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { ProjectForm } from '@app/features/projects/components/project-form/project-form';
import { ProjectMemberForm } from '@app/features/projects/components/project-member-form/project-member-form';
import {
  ProjectMemberList,
  ProjectMemberRoleChange,
} from '@app/features/projects/components/project-member-list/project-member-list';
import { ConfirmationModal } from '@app/shared/components/confirmation-modal/confirmation-modal';

type DetailDeleteTarget =
  { kind: 'project'; project: Project } | { kind: 'member'; member: ProjectMember };

@Component({
  selector: 'app-project-detail-page',
  imports: [ProjectForm, ProjectMemberForm, ProjectMemberList, ConfirmationModal],
  templateUrl: './project-detail-page.html',
})
export class ProjectDetailPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly projectService = inject(ProjectService);
  private readonly projectMemberService = inject(ProjectMemberService);
  private readonly authService = inject(AuthService);

  @ViewChild(ProjectMemberForm) private readonly memberForm?: ProjectMemberForm;

  protected readonly project = signal<Project | null>(null);
  protected readonly members = signal<ProjectMember[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly isSubmitting = signal(false);
  protected readonly isAdding = signal(false);
  protected readonly updatingMemberId = signal<string | null>(null);
  protected readonly removingMemberId = signal<string | null>(null);
  protected readonly showForm = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formErrorMessage = signal<string | null>(null);
  protected readonly memberFormErrorMessage = signal<string | null>(null);
  protected readonly notFound = signal(false);
  protected readonly forbidden = signal(false);
  protected readonly currentUser = this.authService.currentUser;
  protected readonly deleteTarget = signal<DetailDeleteTarget | null>(null);
  protected readonly isDeleting = signal(false);

  protected readonly projectId = this.route.snapshot.paramMap.get('projectId') ?? '';

  ngOnInit(): void {
    this.loadProject();
  }

  protected loadProject(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    this.notFound.set(false);
    this.forbidden.set(false);

    forkJoin({
      project: this.projectService.findById(this.projectId),
      members: this.projectMemberService.list(this.projectId),
    })
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: ({ project, members }) => {
          this.project.set(project);
          this.members.set(members);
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
    this.deleteTarget.set({ kind: 'project', project });
  }

  protected removeMember(member: ProjectMember): void {
    this.deleteTarget.set({ kind: 'member', member });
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

    if (target.kind === 'project') {
      this.confirmDeleteProject(target.project);
      return;
    }

    this.confirmRemoveMember(target.member);
  }

  protected addMember(request: AddProjectMemberRequest): void {
    if (this.isAdding()) {
      return;
    }

    this.isAdding.set(true);
    this.memberFormErrorMessage.set(null);

    this.projectMemberService
      .add(this.projectId, request)
      .pipe(finalize(() => this.isAdding.set(false)))
      .subscribe({
        next: (member) => {
          this.members.update((members) => [...members, member]);
          this.memberForm?.reset();
        },
        error: (error: unknown) =>
          this.memberFormErrorMessage.set(
            apiErrorMessage(error, 'Não foi possível adicionar o membro.'),
          ),
      });
  }

  protected changeRole(change: ProjectMemberRoleChange): void {
    if (this.updatingMemberId()) {
      return;
    }

    this.updatingMemberId.set(change.member.id);
    this.errorMessage.set(null);

    this.projectMemberService
      .updateRole(this.projectId, change.member.id, { role: change.role as ManageableProjectRole })
      .pipe(finalize(() => this.updatingMemberId.set(null)))
      .subscribe({
        next: (member) =>
          this.members.update((members) =>
            members.map((item) => (item.id === member.id ? member : item)),
          ),
        error: (error: unknown) =>
          this.errorMessage.set(
            apiErrorMessage(error, 'Não foi possível alterar o papel do membro.'),
          ),
      });
  }

  private confirmDeleteProject(project: Project): void {
    this.isDeleting.set(true);
    this.errorMessage.set(null);

    this.projectService
      .delete(project.id)
      .pipe(finalize(() => this.isDeleting.set(false)))
      .subscribe({
        next: () => void this.router.navigate(['/projects']),
        error: (error: unknown) => {
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível excluir o projeto.'));
          this.deleteTarget.set(null);
        },
      });
  }

  private confirmRemoveMember(member: ProjectMember): void {
    this.isDeleting.set(true);
    this.removingMemberId.set(member.id);
    this.errorMessage.set(null);

    this.projectMemberService
      .remove(this.projectId, member.id)
      .pipe(
        finalize(() => {
          this.removingMemberId.set(null);
          this.isDeleting.set(false);
        }),
      )
      .subscribe({
        next: () => {
          this.members.update((members) => members.filter((item) => item.id !== member.id));
          this.deleteTarget.set(null);
        },
        error: (error: unknown) => {
          (this.errorMessage.set(apiErrorMessage(error, 'Não foi possível remover o membro.')),
            this.deleteTarget.set(null));
        },
      });
  }

  protected deleteTitle(): string {
    const target = this.deleteTarget();

    return target?.kind === 'member' ? 'Remover membro' : 'Excluir projeto';
  }

  protected deleteDescription(): string {
    const target = this.deleteTarget();

    if (!target) {
      return '';
    }

    if (target.kind === 'member') {
      return `Tem certeza que deseja remover ${target.member.name} deste projeto?`;
    }

    return `Tem certeza que deseja excluir o projeto "${target.project.name}"? Esta ação não pode ser desfeita.`;
  }

  protected deleteConfirmLabel(): string {
    const target = this.deleteTarget();

    return target?.kind === 'member' ? 'Remover membro' : 'Excluir projeto';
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

  protected canAddMembers(project: Project): boolean {
    return project.currentUserRole === 'OWNER' || project.currentUserRole === 'ADMIN';
  }
}

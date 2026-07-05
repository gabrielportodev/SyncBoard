import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, ViewChild, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';

import {
  AddProjectMemberRequest,
  ManageableProjectRole,
  Project,
  ProjectMember,
} from '@app/core/models/project.model';
import { AuthService } from '@app/core/services/auth.service';
import { ProjectMemberService } from '@app/core/services/project-member.service';
import { ProjectService } from '@app/core/services/project.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { ProjectMemberForm } from '@app/features/projects/components/project-member-form/project-member-form';
import {
  ProjectMemberList,
  ProjectMemberRoleChange,
} from '@app/features/projects/components/project-member-list/project-member-list';

@Component({
  selector: 'app-project-members-page',
  imports: [ProjectMemberForm, ProjectMemberList, RouterLink],
  templateUrl: './project-members-page.html',
})
export class ProjectMembersPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly projectService = inject(ProjectService);
  private readonly projectMemberService = inject(ProjectMemberService);
  private readonly authService = inject(AuthService);

  @ViewChild(ProjectMemberForm) private readonly memberForm?: ProjectMemberForm;

  protected readonly project = signal<Project | null>(null);
  protected readonly members = signal<ProjectMember[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly isAdding = signal(false);
  protected readonly updatingMemberId = signal<string | null>(null);
  protected readonly removingMemberId = signal<string | null>(null);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly formErrorMessage = signal<string | null>(null);
  protected readonly notFound = signal(false);
  protected readonly forbidden = signal(false);
  protected readonly currentUser = this.authService.currentUser;

  protected readonly projectId = this.route.snapshot.paramMap.get('projectId') ?? '';

  ngOnInit(): void {
    this.loadPage();
  }

  protected loadPage(): void {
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

          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível carregar os membros.'));
        },
      });
  }

  protected addMember(request: AddProjectMemberRequest): void {
    if (this.isAdding()) {
      return;
    }

    this.isAdding.set(true);
    this.formErrorMessage.set(null);

    this.projectMemberService
      .add(this.projectId, request)
      .pipe(finalize(() => this.isAdding.set(false)))
      .subscribe({
        next: (member) => {
          this.members.update((members) => [...members, member]);
          this.memberForm?.reset();
        },
        error: (error: unknown) =>
          this.formErrorMessage.set(apiErrorMessage(error, 'Não foi possível adicionar o membro.')),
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
          this.members.update((members) => members.map((item) => (item.id === member.id ? member : item))),
        error: (error: unknown) =>
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível alterar o papel do membro.')),
      });
  }

  protected removeMember(member: ProjectMember): void {
    if (!window.confirm(`Remover ${member.name} do projeto?`)) {
      return;
    }

    this.removingMemberId.set(member.id);
    this.errorMessage.set(null);

    this.projectMemberService
      .remove(this.projectId, member.id)
      .pipe(finalize(() => this.removingMemberId.set(null)))
      .subscribe({
        next: () => this.members.update((members) => members.filter((item) => item.id !== member.id)),
        error: (error: unknown) =>
          this.errorMessage.set(apiErrorMessage(error, 'Não foi possível remover o membro.')),
      });
  }

  protected canAddMembers(project: Project): boolean {
    return project.currentUserRole === 'OWNER' || project.currentUserRole === 'ADMIN';
  }
}

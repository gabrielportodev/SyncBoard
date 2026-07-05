import { DatePipe } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ManageableProjectRole, ProjectMember, ProjectRole } from '@app/core/models/project.model';

export interface ProjectMemberRoleChange {
  member: ProjectMember;
  role: ManageableProjectRole;
}

@Component({
  selector: 'app-project-member-list',
  imports: [DatePipe, FormsModule],
  templateUrl: './project-member-list.html',
})
export class ProjectMemberList implements OnChanges {
  @Input({ required: true }) members: ProjectMember[] = [];
  @Input({ required: true }) currentUserRole!: ProjectRole;
  @Input() currentUserId: string | null = null;
  @Input() updatingMemberId: string | null = null;
  @Input() removingMemberId: string | null = null;
  @Output() changeRole = new EventEmitter<ProjectMemberRoleChange>();
  @Output() removeMember = new EventEmitter<ProjectMember>();

  protected readonly selectedRoles: Record<string, ManageableProjectRole> = {};

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['members']) {
      for (const member of this.members) {
        if (member.role !== 'OWNER') {
          this.selectedRoles[member.id] = member.role;
        }
      }
    }
  }

  protected roleLabel(role: ProjectRole): string {
    const labels: Record<ProjectRole, string> = {
      OWNER: 'Dono',
      ADMIN: 'Administrador',
      MEMBER: 'Membro',
    };

    return labels[role];
  }

  protected canManage(member: ProjectMember): boolean {
    if (member.role === 'OWNER' || member.userId === this.currentUserId) {
      return false;
    }

    if (this.currentUserRole === 'OWNER') {
      return member.role === 'ADMIN' || member.role === 'MEMBER';
    }

    return this.currentUserRole === 'ADMIN' && member.role === 'MEMBER';
  }

  protected canSubmitRole(member: ProjectMember): boolean {
    return this.canManage(member) && this.selectedRoles[member.id] !== member.role;
  }

  protected emitRoleChange(member: ProjectMember): void {
    const role = this.selectedRoles[member.id];

    if (!role || !this.canSubmitRole(member)) {
      return;
    }

    this.changeRole.emit({ member, role });
  }
}

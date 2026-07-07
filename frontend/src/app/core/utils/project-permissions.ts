import { Project, ProjectRole } from '@app/core/models/project.model';

export function canManageProject(project: Project): boolean {
  return project.currentUserRole === 'OWNER' || project.currentUserRole === 'ADMIN';
}

export function canDeleteProject(project: Project): boolean {
  return project.currentUserRole === 'OWNER';
}

export function projectRoleLabel(role: ProjectRole): string {
  const labels: Record<ProjectRole, string> = {
    OWNER: 'Dono',
    ADMIN: 'Administrador',
    MEMBER: 'Membro',
  };

  return labels[role];
}

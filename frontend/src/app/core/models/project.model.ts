export type ProjectRole = 'OWNER' | 'ADMIN' | 'MEMBER';

export interface Project {
  id: string;
  name: string;
  description?: string;
  ownerId: string;
  ownerName: string;
  currentUserRole: ProjectRole;
  createdAt: string;
  updatedAt: string;
}

export interface CreateProjectRequest {
  name: string;
  description?: string;
}

export interface UpdateProjectRequest {
  name: string;
  description?: string;
}

export interface ProjectMember {
  id: string;
  userId: string;
  name: string;
  email: string;
  role: ProjectRole;
  createdAt: string;
}

export interface AddProjectMemberRequest {
  email: string;
  role: ManageableProjectRole;
}

export interface UpdateProjectMemberRoleRequest {
  role: ManageableProjectRole;
}

export type ManageableProjectRole = Exclude<ProjectRole, 'OWNER'>;

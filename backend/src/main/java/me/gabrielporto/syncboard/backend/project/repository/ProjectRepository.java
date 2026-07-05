package me.gabrielporto.syncboard.backend.project.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import me.gabrielporto.syncboard.backend.project.domain.Project;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

}

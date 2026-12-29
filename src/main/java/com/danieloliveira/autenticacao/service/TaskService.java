package com.danieloliveira.autenticacao.service;

import com.danieloliveira.autenticacao.domain.Task;
import com.danieloliveira.autenticacao.dto.TaskDto;
import com.danieloliveira.autenticacao.exception.AccessDeniedException;
import com.danieloliveira.autenticacao.exception.TaskNotFoundException;
import com.danieloliveira.autenticacao.mapper.TaskMapper;
import com.danieloliveira.autenticacao.repository.TaskRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;

    public TaskDto createTask(TaskDto taskRequestDto, String tokenSubject, String role) {
        requireAllowedRole(role);

        Task task = new Task();
        task.setTitle(taskRequestDto.getTitle());
        task.setDescription(taskRequestDto.getDescription());
        task.setStatus(taskRequestDto.getStatus());
        task.setUserId(tokenSubject); // associando a tarefa ao usuário que fez a requisição

        return taskMapper.toDto(taskRepository.save(task));
    }

    public Page<TaskDto> getAllTasks(String tokenSubject, String role, Pageable pageable) {
        if ("ROLE_ADMIN".equals(role) || "ROLE_MANAGER".equals(role)) {
            return taskRepository.findAll(pageable)
                    .map(taskMapper::toDto);
        }

        if ("ROLE_USER".equals(role)) {
            return taskRepository.findByUserId(tokenSubject, pageable)
                    .map(taskMapper::toDto);
        }

        throw new AccessDeniedException("Você não tem permissão para listar tarefas");
    }

    public TaskDto getTaskById(String tokenSubject, String role, Long id) {
        return taskMapper.toDto(findAccessibleTask(tokenSubject, role, id));
    }

    @Transactional
    public TaskDto updateTask(String tokenSubject, String role, Long id, TaskDto taskRequestDto) {
        Task task = findAccessibleTask(tokenSubject, role, id);
        return updateEntity(task, taskRequestDto);
    }

    @Transactional
    public void deleteTask(String tokenSubject, String role, Long id) {
        requireAllowedRole(role);

        if ("ROLE_USER".equals(role)) {
            if (taskRepository.deleteByIdAndUserId(id, tokenSubject) == 0) {
                throw new TaskNotFoundException("Tarefa não encontrada");
            }
            return;
        }

        findAccessibleTask(tokenSubject, role, id);
        taskRepository.deleteById(id);
    }

    private Task findAccessibleTask(String tokenSubject, String role, Long id) {
        requireAllowedRole(role);

        return ("ROLE_USER".equals(role)
                ? taskRepository.findByIdAndUserId(id, tokenSubject)
                : taskRepository.findById(id))
                .orElseThrow(() -> new TaskNotFoundException("Tarefa não encontrada"));
    }

    private void requireAllowedRole(String role) {
        if (!"ROLE_ADMIN".equals(role) && !"ROLE_MANAGER".equals(role) && !"ROLE_USER".equals(role)) {
            throw new AccessDeniedException("Você não tem permissão para realizar esta operação");
        }
    }

    /// //////////////// METODO AUXILIAR PARA ATUALIZAR A ENTIDADE TASK ///////////////////
    private TaskDto updateEntity(Task task, TaskDto taskRequestDto) {
        task.setTitle(taskRequestDto.getTitle());
        task.setDescription(taskRequestDto.getDescription());
        task.setStatus(taskRequestDto.getStatus());
        return taskMapper.toDto(taskRepository.save(task));
    }
}

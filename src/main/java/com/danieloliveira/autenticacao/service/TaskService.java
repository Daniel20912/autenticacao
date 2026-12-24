package com.danieloliveira.autenticacao.service;

import com.danieloliveira.autenticacao.domain.Task;
import com.danieloliveira.autenticacao.dto.TaskDto;
import com.danieloliveira.autenticacao.mapper.TaskMapper;
import com.danieloliveira.autenticacao.repository.TaskRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;

    public TaskDto createTask(TaskDto taskRequestDto, String tokenSubject) {
        Task task = new Task();
        task.setTitle(taskRequestDto.getTitle());
        task.setDescription(taskRequestDto.getDescription());
        task.setStatus(taskRequestDto.getStatus());
        task.setUserId(tokenSubject); // associando a tarefa ao usuário que fez a requisição

        return taskMapper.toDto(taskRepository.save(task));
    }

    public List<TaskDto> getAllTasks(String tokenSubject, String role) {
        switch (role) {
            case "ROLE_ADMIN", "ROLE_MANAGER" -> {
                return taskRepository.findAll().stream()
                        .map(taskMapper::toDto)
                        .toList();
            }
            case "ROLE_USER" -> {
                return taskRepository.findByUserId(tokenSubject).stream()
                        .map(taskMapper::toDto)
                        .toList();
            }
            case null, default -> {
                throw new RuntimeException("Role not found in token");
            }
        }
    }

    public TaskDto getTaskById(String tokenSubject, String role, Long id) {
        switch (role) {
            case "ROLE_ADMIN", "ROLE_MANAGER" -> {
                Task task = taskRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Task not found"));
                return taskMapper.toDto(task);
            }
            case "ROLE_USER" -> {
                Task task = taskRepository.findByIdAndUserId(id, tokenSubject)
                        .orElseThrow(() -> new RuntimeException("Task not found or you don't have permission to access it"));
                return taskMapper.toDto(task);
            }
            case null, default -> {
                throw new RuntimeException("Role not found in token");
            }
        }
    }

    @Transactional
    public TaskDto updateTask(String tokenSubject, String role, Long id, TaskDto taskRequestDto) {
        switch (role) {
            case "ROLE_ADMIN", "ROLE_MANAGER" -> {
                Task task = taskRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Task not found"));
                return updateEntity(task, taskRequestDto);
            }
            case "ROLE_USER" -> {
                Task task = taskRepository.findByIdAndUserId(id, tokenSubject)
                        .orElseThrow(() -> new RuntimeException("Task not found or you don't have permission to access it"));
                return updateEntity(task, taskRequestDto);
            }
            case null, default -> {
                throw new RuntimeException("Role not found in token");
            }
        }
    }

    public TaskDto deleteTask(String tokenSubject, String role, Long id) {
        switch (role) {
            case "ROLE_ADMIN", "ROLE_MANAGER" -> {
                Task task = taskRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Task not found"));
                TaskDto taskDto = taskMapper.toDto(task);
                taskRepository.delete(task);
                return taskDto;
            }
            case "ROLE_USER" -> {
                Task task = taskRepository.findByIdAndUserId(id, tokenSubject)
                        .orElseThrow(() -> new RuntimeException("Task not found or you don't have permission to access it"));
                TaskDto taskDto = taskMapper.toDto(task);
                taskRepository.deleteByIdAndUserId(id, tokenSubject);
                return taskDto;
            }
            case null, default -> {
                throw new RuntimeException("Role not found in token");
            }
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

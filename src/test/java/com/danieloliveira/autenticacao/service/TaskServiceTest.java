package com.danieloliveira.autenticacao.service;

import com.danieloliveira.autenticacao.domain.Task;
import com.danieloliveira.autenticacao.domain.TaskStatus;
import com.danieloliveira.autenticacao.dto.TaskDto;
import com.danieloliveira.autenticacao.exception.TaskNotFoundException;
import com.danieloliveira.autenticacao.mapper.TaskMapper;
import com.danieloliveira.autenticacao.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final String USER_ID = "user-123";
    private static final String OTHER_USER_ID = "user-456";

    @Mock
    private TaskRepository taskRepository;

    private TaskService taskService;

    private static Task task(Long id, String userId, String title) {
        Task task = new Task();
        task.setId(id);
        task.setUserId(userId);
        task.setTitle(title);
        task.setDescription("Descrição");
        task.setStatus(TaskStatus.PENDING);
        return task;
    }

    private static TaskDto taskDto(String title, String description, String status) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTitle(title);
        taskDto.setDescription(description);
        taskDto.setStatus(TaskStatus.valueOf(status));
        return taskDto;
    }

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, new TaskMapper());
    }

    @Test
    void createsTaskForAuthenticatedUser() {
        TaskDto request = taskDto("Nova tarefa", "Descrição", "PENDING");
        doAnswer(invocation -> invocation.getArgument(0))
                .when(taskRepository).save(any(Task.class));

        TaskDto result = taskService.createTask(request, USER_ID, "ROLE_USER");

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(taskCaptor.capture());
        Task savedTask = taskCaptor.getValue();
        assertEquals(USER_ID, savedTask.getUserId());
        assertEquals(request.getTitle(), result.getTitle());
        assertEquals(request.getDescription(), result.getDescription());
        assertEquals(request.getStatus(), result.getStatus());
    }

    @Test
    void userListsOnlyTheirTasks() {
        Pageable pageable = PageRequest.of(0, 10);
        Task ownTask = task(1L, USER_ID, "Minha tarefa");
        when(taskRepository.findByUserId(USER_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(ownTask), pageable, 1));

        Page<TaskDto> result = taskService.getAllTasks(USER_ID, "ROLE_USER", pageable);

        assertEquals(List.of("Minha tarefa"), result.getContent().stream().map(TaskDto::getTitle).toList());
        assertEquals(1, result.getTotalElements());
        verify(taskRepository).findByUserId(USER_ID, pageable);
        verify(taskRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void managerListsAllTasks() {
        Pageable pageable = PageRequest.of(0, 10);
        when(taskRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(
                task(1L, USER_ID, "Tarefa 1"),
                task(2L, OTHER_USER_ID, "Tarefa 2")), pageable, 2));

        Page<TaskDto> result = taskService.getAllTasks("manager-1", "ROLE_MANAGER", pageable);

        assertEquals(List.of("Tarefa 1", "Tarefa 2"),
                result.getContent().stream().map(TaskDto::getTitle).toList());
        assertEquals(2, result.getTotalElements());
        verify(taskRepository).findAll(pageable);
        verify(taskRepository, never()).findByUserId(anyString(), any(Pageable.class));
    }

    @Test
    void managerFiltersTasksByTitle() {
        Pageable pageable = PageRequest.of(0, 10);
        when(taskRepository.findByTitleContainingIgnoreCase("tarefa", pageable))
                .thenReturn(new PageImpl<>(List.of(
                        task(1L, USER_ID, "Minha tarefa")), pageable, 1));

        Page<TaskDto> result = taskService.getAllTasks(
                "manager-1", "ROLE_MANAGER", pageable, null, "  tarefa  ");

        assertEquals(List.of("Minha tarefa"),
                result.getContent().stream().map(TaskDto::getTitle).toList());
        verify(taskRepository).findByTitleContainingIgnoreCase("tarefa", pageable);
        verify(taskRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void userFiltersOnlyTheirTasksByTitle() {
        Pageable pageable = PageRequest.of(0, 10);
        when(taskRepository.findByUserIdAndTitleContainingIgnoreCase(USER_ID, "minha", pageable))
                .thenReturn(new PageImpl<>(List.of(
                        task(1L, USER_ID, "Minha tarefa")), pageable, 1));

        Page<TaskDto> result = taskService.getAllTasks(
                USER_ID, "ROLE_USER", pageable, null, "minha");

        assertEquals(List.of("Minha tarefa"),
                result.getContent().stream().map(TaskDto::getTitle).toList());
        verify(taskRepository).findByUserIdAndTitleContainingIgnoreCase(USER_ID, "minha", pageable);
        verify(taskRepository, never()).findByUserId(anyString(), any(Pageable.class));
    }

    @Test
    void userFindsTheirOwnTask() {
        Task ownTask = task(1L, USER_ID, "Minha tarefa");
        when(taskRepository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(ownTask));

        TaskDto result = taskService.getTaskById(USER_ID, "ROLE_USER", 1L);

        assertEquals("Minha tarefa", result.getTitle());
        verify(taskRepository).findByIdAndUserId(1L, USER_ID);
        verify(taskRepository, never()).findById(1L);
    }

    @Test
    void userCannotFindAnotherUsersTask() {
        when(taskRepository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class,
                () -> taskService.getTaskById(USER_ID, "ROLE_USER", 1L));

        verify(taskRepository).findByIdAndUserId(1L, USER_ID);
        verify(taskRepository, never()).findById(1L);
    }

    @Test
    void userUpdatesTheirOwnTask() {
        Task ownTask = task(1L, USER_ID, "Título antigo");
        when(taskRepository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(ownTask));
        doAnswer(invocation -> invocation.getArgument(0))
                .when(taskRepository).save(any(Task.class));

        TaskDto result = taskService.updateTask(
                USER_ID, "ROLE_USER", 1L, taskDto("Título novo", "Atualizada", "COMPLETED"));

        assertEquals("Título novo", result.getTitle());
        assertEquals("Atualizada", result.getDescription());
        assertEquals(TaskStatus.COMPLETED, result.getStatus());
        assertEquals(USER_ID, ownTask.getUserId());
        verify(taskRepository).save(ownTask);
    }

    @Test
    void userCannotUpdateAnotherUsersTask() {
        when(taskRepository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class,
                () -> taskService.updateTask(
                        USER_ID, "ROLE_USER", 1L, taskDto("Alterada", "Descrição", "COMPLETED")));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void userDeletesTheirOwnTask() {
        when(taskRepository.deleteByIdAndUserId(1L, USER_ID)).thenReturn(1);

        taskService.deleteTask(USER_ID, "ROLE_USER", 1L);

        verify(taskRepository).deleteByIdAndUserId(1L, USER_ID);
        verify(taskRepository, never()).deleteById(1L);
    }

    @Test
    void userCannotDeleteAnotherUsersTask() {
        when(taskRepository.deleteByIdAndUserId(1L, USER_ID)).thenReturn(0);

        assertThrows(TaskNotFoundException.class,
                () -> taskService.deleteTask(USER_ID, "ROLE_USER", 1L));

        verify(taskRepository).deleteByIdAndUserId(1L, USER_ID);
        verify(taskRepository, never()).deleteById(1L);
    }

    @Test
    void managerDeletesAnotherUsersTask() {
        Task task = task(1L, OTHER_USER_ID, "Tarefa alheia");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        taskService.deleteTask("manager-1", "ROLE_MANAGER", 1L);

        verify(taskRepository).deleteById(1L);
        verify(taskRepository, never()).deleteByIdAndUserId(anyLong(), anyString());
    }
}

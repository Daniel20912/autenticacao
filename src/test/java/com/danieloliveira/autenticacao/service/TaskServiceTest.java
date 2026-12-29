package com.danieloliveira.autenticacao.service;

import com.danieloliveira.autenticacao.domain.Task;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        task.setStatus("PENDING");
        return task;
    }

    private static TaskDto taskDto(String title, String description, String status) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTitle(title);
        taskDto.setDescription(description);
        taskDto.setStatus(status);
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
        Task ownTask = task(1L, USER_ID, "Minha tarefa");
        when(taskRepository.findByUserId(USER_ID)).thenReturn(List.of(ownTask));

        List<TaskDto> result = taskService.getAllTasks(USER_ID, "ROLE_USER");

        assertEquals(List.of("Minha tarefa"), result.stream().map(TaskDto::getTitle).toList());
        verify(taskRepository).findByUserId(USER_ID);
        verify(taskRepository, never()).findAll();
    }

    @Test
    void managerListsAllTasks() {
        when(taskRepository.findAll()).thenReturn(List.of(
                task(1L, USER_ID, "Tarefa 1"),
                task(2L, OTHER_USER_ID, "Tarefa 2")));

        List<TaskDto> result = taskService.getAllTasks("manager-1", "ROLE_MANAGER");

        assertEquals(List.of("Tarefa 1", "Tarefa 2"),
                result.stream().map(TaskDto::getTitle).toList());
        verify(taskRepository).findAll();
        verify(taskRepository, never()).findByUserId(any());
    }

    @Test
    void userFindsTheirOwnTask() {
        Task ownTask = task(1L, USER_ID, "Minha tarefa");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(ownTask));

        TaskDto result = taskService.getTaskById(USER_ID, "ROLE_USER", 1L);

        assertEquals("Minha tarefa", result.getTitle());
    }

    @Test
    void userCannotFindAnotherUsersTask() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task(1L, OTHER_USER_ID, "Privada")));

        assertThrows(TaskNotFoundException.class,
                () -> taskService.getTaskById(USER_ID, "ROLE_USER", 1L));
    }

    @Test
    void userUpdatesTheirOwnTask() {
        Task ownTask = task(1L, USER_ID, "Título antigo");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(ownTask));
        doAnswer(invocation -> invocation.getArgument(0))
                .when(taskRepository).save(any(Task.class));

        TaskDto result = taskService.updateTask(
                USER_ID, "ROLE_USER", 1L, taskDto("Título novo", "Atualizada", "DONE"));

        assertEquals("Título novo", result.getTitle());
        assertEquals("Atualizada", result.getDescription());
        assertEquals("DONE", result.getStatus());
        assertEquals(USER_ID, ownTask.getUserId());
        verify(taskRepository).save(ownTask);
    }

    @Test
    void userCannotUpdateAnotherUsersTask() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task(1L, OTHER_USER_ID, "Privada")));

        assertThrows(TaskNotFoundException.class,
                () -> taskService.updateTask(
                        USER_ID, "ROLE_USER", 1L, taskDto("Alterada", "Descrição", "DONE")));

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void userDeletesTheirOwnTask() {
        Task ownTask = task(1L, USER_ID, "Minha tarefa");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(ownTask));

        taskService.deleteTask(USER_ID, "ROLE_USER", 1L);

        verify(taskRepository).delete(ownTask);
    }

    @Test
    void managerDeletesAnotherUsersTask() {
        Task task = task(1L, OTHER_USER_ID, "Tarefa alheia");
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        taskService.deleteTask("manager-1", "ROLE_MANAGER", 1L);

        verify(taskRepository).delete(task);
    }
}

package com.danieloliveira.autenticacao.mapper;

import com.danieloliveira.autenticacao.domain.Task;
import com.danieloliveira.autenticacao.dto.TaskDto;
import org.springframework.stereotype.Component;

@Component
public class TaskMapper {

    public TaskDto toDto(Task task) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTitle(task.getTitle());
        taskDto.setDescription(task.getDescription());
        taskDto.setStatus(task.getStatus());
        return taskDto;
    }
}

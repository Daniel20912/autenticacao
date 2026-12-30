package com.danieloliveira.autenticacao.dto;

import com.danieloliveira.autenticacao.domain.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TaskDto {

    @NotBlank(message = "O título da tarefa é obrigatório")
    private String title;
    private String description;

    @NotBlank(message = "O status da tarefa é obrigatório")
    private TaskStatus status;
}

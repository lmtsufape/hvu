package br.edu.ufape.hvu.sfar.shared.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RedefinirSenhaRequest(
        @NotBlank(message = "A nova senha é obrigatória.")
        @Size(min = 8, max = 128, message = "A nova senha deve ter entre 8 e 128 caracteres.")
        String novaSenha
) {
}

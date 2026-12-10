package br.edu.ufape.hvu.controller.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProdutoStatusRequest {

    @NotNull(message = "Status ativo do produto é obrigatório")
    private Boolean ativo;
}

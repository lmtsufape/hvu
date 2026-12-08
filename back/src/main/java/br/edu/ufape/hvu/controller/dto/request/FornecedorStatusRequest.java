package br.edu.ufape.hvu.controller.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class FornecedorStatusRequest {

    @NotNull(message = "Status ativo do fornecedor é obrigatório")
    private Boolean ativo;
}

# Cadastro de materiais

## Objetivo
Cadastrar materiais que poderão ser associados aos cursos.

## Dados obrigatórios
- Código: único no catálogo.
- Descrição: não pode estar vazia nem conter apenas espaços.
- Tipo: APOSTILA ou KIT_ESTOJO.

## Regras
- Não permitir códigos duplicados.
- O kit estojo representa um conjunto completo.
- As quantidades são registradas no evento, não no catálogo.

## Critérios de aceitação
- Dados válidos e código novo: cadastrar o material.
- Código existente: recusar e informar a duplicidade.
- Campo obrigatório ausente ou inválido: recusar e indicar o problema.

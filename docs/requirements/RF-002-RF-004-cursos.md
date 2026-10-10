# RF-002 e RF-004 ? Cadastro e composicao de cursos

## Objetivo
Cadastrar cursos e definir os materiais previstos por aluno.

## Dados
- Nome do curso: obrigatorio.
- Composicao: lista de materiais previamente cadastrados.
- Cada material representa uma unidade prevista por aluno.

## Regras
- Nao aceitar nome vazio ou composto apenas por espacos.
- Nao repetir um material na composicao do mesmo curso.
- O estojo representa um kit completo.
- A composicao indica a entrega prevista, nao a entrega realizada.
- Quantidades recebidas e entregues sao registradas no evento.
- Alteracoes na composicao nao modificam eventos ja cadastrados.

## Exemplo: Brigada de incendio
- Uma apostila de combate a incendio por aluno.
- Uma apostila de primeiros socorros por aluno.
- Um kit estojo por aluno.

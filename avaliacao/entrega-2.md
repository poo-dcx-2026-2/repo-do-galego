# Entrega 2

A Entrega 2 mantém o código, a suíte, o diagrama e a documentação da Entrega 1. A ordenação de usuários e a falta de teste de regressão permanecem.

Alguns testes estão falhando:
- Baixa de exemplar reservado (a operação lança exceção);
- desempate do histórico (retorna `E-9` antes de `E-10` na mesma data);
- e a ordenação dos atrasados (segue a ordem de inserção em vez da data de vencimento).

Para tornar a entrega verificável, versione o código-fonte e os testes no projeto Maven da `main` por meio de PR. Os testes enviados são os do template e deixam de fora justamente os casos em que apareceram divergências.

## Checklist de ajustes

- [ ] Permitir a baixa de exemplar reservado e manter a reserva aguardando na fila.
- [ ] Ordenar o histórico pela data e pela sequência real de registro no empate. Ordenar os atrasados pelo vencimento e os usuários por nome, ignorando maiúsculas.
- [ ] Escrever testes próprios de circulação, exceções, persistência em diretório temporário e da extensão de disponibilidade por categoria.
- [ ] Separar persistência da fachada e rejeitar valores inválidos nos arquivos carregados. Atualizar o UML para refletir a divisão das responsabilidades.
- [ ] Versionar o código-fonte em PR, registrar a revisão e confirmar que o pipeline executa os testes da implementação.

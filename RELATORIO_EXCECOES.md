# Relatório de auditoria de exceções

Escopo: todo o código em `src/main/java/br/edu/ifba/controleveiculos` (camadas
`model`, `service`, `structures` e `ui`) e o teste `IntegracaoRegrasNegocioTest`.
Objetivo: encontrar os pontos onde o código deveria lançar uma exceção e não lança.

Método: leitura completa dos 53 arquivos, mais um programa de sondagem com 22
cenários, compilado fora do repositório. Os achados marcados como **confirmado**
foram observados em execução.

Este arquivo é a fonte da verdade da tarefa de correção. O andamento de cada
achado fica na seção 7 (Status dos achados).

---

## 1. Mapa de exceções do projeto

| Exceção | Onde é lançada | Quem captura |
|---|---|---|
| `RegraNegocioException` | Serviços de Aluguel, Categoria, Manutenção, Reserva e Veículo | TelaVeiculo, TelaReserva, TelaManutencao, TelaRetirada, TelaDevolucao. **Não capturam:** TelaAluguel, TelaDisponibilidade, ConsoleMenu, App |
| `VeiculoIndisponivelException` (subclasse da anterior) | `AluguelService.registrarRetirada`, `ReservaService.reservar` | Capturada como `RegraNegocioException` |
| `IllegalArgumentException` | ServicoUsuario, `ManutencaoService.setLimiteKmManutencao`, `Usuario.gerarHash`, `ListaUsuarios`, e também na UI (`MenuUsuarios.lerPerfil`, `TelaVeiculo`) | App (só no cadastro do admin), MenuUsuarios, TelaVeiculo, TelaReserva, TelaManutencao |
| `IllegalStateException` | ServicoUsuario, `Aluguel.exigirDevolvido`, `ListaUsuarios.anexar`, `Entrada.texto` | **Só** MenuUsuarios |
| `NullPointerException` (`Objects.requireNonNull`) | Aluguel, Reserva, Manutencao, Veiculo, ReservaInfo, DevolucaoResultado, FilaPrioridade, `Lista.ordenar` | **Ninguém** |
| `SecurityException` (também já é padrão do projeto) | ServicoDashboard, ServicoUsuario | TelaDashboard, MenuUsuarios |
| `NumberFormatException` / `DateTimeParseException` | `Entrada.inteiro/decimal`, TelaDevolucao; parse de datas em 4 telas | Todas tratadas corretamente |
| `IndexOutOfBoundsException` / `NoSuchElementException` | Lista, ListaUsuarios, iteradores, `Scanner.nextLine()` | **Ninguém** |

Nem `ConsoleMenu.exibir()` nem `App.main()` têm um `catch` geral. Qualquer
`RuntimeException` que uma tela não capture derruba o programa, e todos os dados
em memória se perdem.

## 2. Regras de negócio que o sistema promete garantir

Fonte: `docs/requisistos/regras-negocio.md`, comentários do código e o teste.

- **RN01** – Placa única: não podem existir dois veículos com a mesma placa.
- **RN02** – Reserva sobreposta: um veículo não pode ter duas reservas em períodos que se sobreponham.
- **RN03** – Manutenção: um veículo em manutenção não pode ser reservado nem alugado.
- **RN04** – Quilometragem: a km da devolução deve ser maior ou igual à km da retirada.
- **RN05** – Status: o veículo tem um dos status do enum `StatusVeiculo` (DISPONIVEL, RESERVADO, ALUGADO, MANUTENCAO).
- **RN06** – Capacidade: a capacidade de passageiros deve ser respeitada (positiva).

Histórias de usuário:

- **US01/US02** – cadastro, consulta, ordenação e remoção da frota.
- **US03** – consulta de disponibilidade por período.
- **US04** – reservas.
- **US05** – retirada (tarefas GDV‑59…67).
- **US06** – devolução (tarefas GDV‑70…76).
- **US07/US08** – manutenção (bloqueio e identificação por quilometragem).
- **US09** – usuários, perfis e permissões.
- **US10** – dashboard.

## 3. Exceções já lançadas que ninguém captura (derrubam o console)

| # | Onde | O que acontece |
|---|---|---|
| C1 | `HistoricoAluguel.java:26` e `:30`, chamados por `TelaAluguel.java:53` | **Confirmado: `ClassCastException` sempre, mesmo com o histórico vazio.** `Lista.toArray()` cria um `Object[]`, e a atribuição a `Aluguel[]` falha. TelaAluguel não tem `try` e ConsoleMenu também não, então o menu "5 → 3 → 1 Histórico completo" **encerra o programa**. Correção: `List<Aluguel> l = new ArrayList<>(); for (Aluguel a : registros) l.add(a);` |
| C2 | `ConsoleMenu.java:71` / `App.java:57` | Não há `catch` geral. TelaRetirada só captura `DateTimeParseException` e `RegraNegocioException`. TelaDevolucao só captura `NumberFormatException` e `RegraNegocioException`. TelaDisponibilidade só captura `DateTimeParseException`. Qualquer NPE, `IllegalStateException` ou `IllegalArgumentException` escapa. Sugestão: envolver o `switch` em `try { … } catch (RuntimeException e) { System.out.println("Erro inesperado: " + e.getMessage()); }` |
| C3 | `Entrada.java:29` | `LEITOR.nextLine()` lança `NoSuchElementException` em EOF (Ctrl+Z ou stdin fechado). Nada captura, em nenhuma tela. |
| C4 | Construtores de Aluguel e Reserva | Um `clienteId` null passado por outro chamador gera NPE em vez de `RegraNegocioException`. A UI atual não passa null. |
| C5 | `App.java:39` | Se o cadastro do admin falhar (senha curta, e-mail inválido), o programa termina em vez de pedir os dados de novo. |

Atenção: se o achado #1 abaixo adotar `SecurityException` em VeiculoService,
TelaVeiculo também precisa capturá-la.

## 4. Validações ausentes (ordenadas por severidade)

| # | Arquivo:linha | Método | O que falta validar | Exceção recomendada | Severidade | Correção sugerida |
|---|---|---|---|---|---|---|
| 1 | `TelaVeiculo.java:43,47,48` / `ConsoleMenu.java:74` / `VeiculoService.java:73,151` | `cadastrar`, `ordenar`, `removerPorPlaca` | **Permissão.** O ATENDENTE (tem `CONSULTAR_VEICULOS`) entra no menu 3 e consegue **cadastrar e remover veículos**. O serviço não verifica `CADASTRAR_VEICULO`/`EDITAR_VEICULO`. | `SecurityException` (padrão do ServicoUsuario) | Alta | `public Veiculo cadastrar(Usuario solicitante, …) { exigir(solicitante, Permissao.CADASTRAR_VEICULO); … }`, passando `logado` para TelaVeiculo |
| 2 | `ServicoUsuario.java:69,89,97,105` | `cadastrar/buscarPorId/listarTodos/alterarDados` sem solicitante | São sobrecargas **públicas** que pulam `exigirGerenciamento`. **Confirmado:** `alterarDados(id,…,ADMINISTRADOR)` promove um atendente a admin sem nenhuma checagem. | `SecurityException` / `IllegalStateException` | Alta | Tornar `private`. Criar `cadastrarAdministradorInicial(...)` com `if (!lista.estaVazia()) throw new IllegalStateException("Administrador inicial já existe.");` |
| 3 | `ManutencaoService.java:88` + `AluguelService.java:137` | `registrarManutencao` / `registrarDevolucao` | Bloqueia um veículo **ALUGADO**. **Confirmado:** na devolução o status volta a DISPONIVEL com a manutenção ainda ativa (RN03 violada). | `VeiculoIndisponivelException` | Alta | `if (veiculos.getStatus(placa) == StatusVeiculo.ALUGADO) throw new VeiculoIndisponivelException("Veículo " + placa + " está alugado.");` e, na devolução, não liberar se houver manutenção ativa |
| 4 | `ReservaService.java:75` | `cancelar` | Põe DISPONIVEL sem olhar o estado real. **Confirmado:** cancelar uma 2ª reserva de um carro **alugado** o deixa DISPONIVEL. | `IllegalStateException` (transição inválida) | Alta | `if (veiculo.getStatus() == RESERVADO && !existeOutraReservaAtiva(placa, r)) atualizarStatus(DISPONIVEL);` |
| 5 | `ManutencaoService.java:221` e `:121` | `existeOutraAtiva` / `concluir` | `existeOutraAtiva` não filtra pela placa. **Confirmado:** cancelar a manutenção do carro A o mantém em MANUTENCAO se o carro B tiver uma ativa. `concluir` libera mesmo que haja outra manutenção ativa do mesmo carro. | `RegraNegocioException` | Alta | `if (m != exceto && m.estaAtiva() && m.getPlaca().equalsIgnoreCase(exceto.getPlaca())) return true;`, e usar isso também em `concluir` |
| 6 | `ManutencaoService.java:147,195` | `identificarNecessidades` / `atenderProximo` | **Confirmado:** cada chamada cria manutenções duplicadas e inclui carros ALUGADOS. `atenderProximo` então muda um carro alugado para MANUTENCAO. | `VeiculoIndisponivelException` | Alta | Pular quando `status == ALUGADO` ou quando já existe manutenção ativa para a placa. Em `atenderProximo`: `if (veiculos.getStatus(p) == ALUGADO) throw new VeiculoIndisponivelException(...)` |
| 7 | `Aluguel.java:59` | `finalizar` | Não checa o status (pode finalizar duas vezes), nem RN04 no modelo, nem devolução antes da retirada. **Confirmado:** `kmPercorridos = -500`. | `IllegalStateException` / `IllegalArgumentException` | Alta | `if (status == FINALIZADO) throw new IllegalStateException("Aluguel já finalizado."); if (km < kmRetirada) throw new IllegalArgumentException("RN04…"); if (data.isBefore(dataRetirada)) throw new IllegalArgumentException(...)` |
| 8 | `VeiculoService.java:60` / `Veiculo.java:100` | `atualizarQuilometragem` / `setQuilometragemAtual` | Aceita **hodômetro voltando** (só barra valores negativos). **Confirmado.** | `RegraNegocioException` | Alta | `if (nova < v.getQuilometragemAtual()) throw new RegraNegocioException("Quilometragem não pode diminuir.");` |
| 9 | `AluguelService.java:78-84` | `registrarRetirada` | A retirada antecipada com reserva usa `prevista = fim da reserva`, mas não verifica se o período `[agora, prevista]` cruza a reserva de **outro** cliente ou uma manutenção agendada (RN02/RN03). | `VeiculoIndisponivelException` | Média | Após calcular `prevista`: `if (manutencao.temManutencaoAtivaNoPeriodo(placa, agora, prevista) ...) throw …`, mais a checagem de reserva de terceiros excluindo a própria |
| 10 | `AluguelService.java:54` / `ReservaService.java:39` | `registrarRetirada` / `reservar` | O CPF do cliente pode ser null (gera NPE), em branco ou sem formato. **Confirmado:** `"  "` é aceito. | `RegraNegocioException` | Média | `if (clienteId == null \|\| !Cpf.valido(clienteId)) throw new RegraNegocioException("CPF inválido.");` (classe utilitária com dígito verificador) |
| 11 | `ReservaService.java:42` | `reservar` | Aceita reserva **no passado**. **Confirmado.** | `RegraNegocioException` | Média | `if (inicio.isBefore(LocalDateTime.now(relogio))) throw new RegraNegocioException("Início não pode estar no passado.");` (injetar `Clock` como no AluguelService) |
| 12 | `DisponibilidadeService.java:32,42` | `estaDisponivel` / `listarDisponiveis` | `fim > início` só é checado na tela. **Confirmado:** `fim < início` retorna `true`, e datas null geram NPE. | `IllegalArgumentException` | Média | `if (inicio == null \|\| fim == null \|\| !fim.isAfter(inicio)) throw new IllegalArgumentException("Período inválido.");` |
| 13 | `ManutencaoService.java:113` | `concluir` | Conclui manutenção **AGENDADA que nunca começou**. **Confirmado.** *Exige ajustar o teste `manutencaoBloqueiaReservaETransitaParaConcluida`.* | `RegraNegocioException` | Média | `if (m.getStatus() != EM_ANDAMENTO) throw new RegraNegocioException("Manutenção " + id + " não foi iniciada.");`, mais um método `iniciar(id)` |
| 14 | `Reserva.java:62` / `Manutencao.java:51` / `Veiculo.java:108` | `setStatus` | Aceita qualquer transição. **Confirmado:** CANCELADA → ATIVA. | `IllegalStateException` | Média | `if (this.status != ATIVA) throw new IllegalStateException("Reserva " + id + " já está " + status);` (no Veiculo: tabela de transições válidas) |
| 15 | `ManutencaoService.java:88` | `registrarManutencao` | `tipo`/`prioridade` null geram NPE em vez de RN. Permite 2 manutenções ativas para o mesmo carro. `kmReferencia` negativo. | `RegraNegocioException` | Média | `if (tipo == null \|\| prioridade == null) throw …; if (kmReferencia < 0) throw …; if (temAtiva(placa)) throw …` |
| 16 | `VeiculoService.java:73` | `cadastrar` | Placa sem formato (antiga ou Mercosul); marca/modelo em branco; ano fora de faixa; **NaN/Infinity aceitos (confirmado)**. | `RegraNegocioException` | Média | `if (!placa.matches("[A-Z]{3}[0-9][A-Z0-9][0-9]{2}")) throw …; if (!Double.isFinite(valorDiaria)) throw …; if (ano < 1950 \|\| ano > Year.now().getValue() + 1) throw …` |
| 17 | `Veiculo.java:25-101` | construtor e setters | Marca/modelo null, `categoria` null (**confirmado:** NPE no `toString`), diária, capacidade e km negativos aceitos via setters. | `IllegalArgumentException` | Média | `this.categoria = Objects.requireNonNull(categoria, "Categoria é obrigatória.");` mais um método `exigirPositivo(...)` nos setters |
| 18 | `VeiculoService.java:112` / `ReservaService.java:121` | `listar()` | Devolve a `Lista` interna mutável. **Confirmado:** `listar().adicionar(...)` duplica uma placa e burla RN01/RN02. | — (encapsulamento) | Média | Retornar uma cópia: `Lista<Veiculo> c = new Lista<>(); veiculos.forEach(c::adicionar); return c;` |
| 19 | `Usuario.java:27,85,93,105` | construtor / `setNome/setEmail/setPerfil` | Nome, e-mail e perfil null. **Confirmado:** NPE em `temPermissao`. | `IllegalArgumentException` | Média | `this.perfil = Objects.requireNonNull(perfil, "Perfil é obrigatório.");` mais checagens de branco |
| 20 | `ServicoUsuario.java:147` | `validarEmail` | Aceita `a@@b` (**confirmado**), `a b@c` e `a@b`. | `IllegalArgumentException` | Média | `if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) throw new IllegalArgumentException("E-mail inválido.");` |
| 21 | `CategoriaService.java:19` | `cadastrar` | Categoria duplicada ("SUV" e "suv"). **Confirmado.** | `RegraNegocioException` | Média | `if (buscarPorNome(nome) != null) throw new RegraNegocioException("Categoria já cadastrada: " + nome);` |
| 22 | `Categoria.java:13,31` | construtor / `setNome` | Nome null ou em branco (**confirmado**). O serviço valida, mas o teste e outros chamadores criam `Categoria` diretamente. | `IllegalArgumentException` | Média | `if (nome == null \|\| nome.isBlank()) throw new IllegalArgumentException("Nome da categoria é obrigatório.");` |
| 23 | `Cliente.java:16` + setters | construtor | Nenhuma validação de CPF, CNH (11 dígitos), e-mail ou telefone. Além disso, a classe não é usada: o CPF circula como `String` livre. | `IllegalArgumentException` | Média | `this.cpf = Cpf.exigirValido(cpf); if (!cnh.matches("\\d{11}")) throw …; if (!telefone.matches("\\d{10,11}")) throw …` |
| 24 | `Aluguel.java:28` | construtor | `kmRetirada < 0`; prevista ≤ retirada; `clienteId` em branco. | `IllegalArgumentException` | Média | `if (!dataPrevistaDevolucao.isAfter(dataRetirada)) throw new IllegalArgumentException(...)` |
| 25 | `Reserva.java:23` / `Manutencao.java:23,47,49` | construtores / `setDataInicio/Fim` | Fim ≤ início só é validado no serviço. Na Manutencao também: motivo em branco e km negativo. | `IllegalArgumentException` | Média | `if (!dataFim.isAfter(dataInicio)) throw new IllegalArgumentException("Fim deve ser posterior ao início.");` |
| 26 | `HistoricoAluguel.java:21` | `registrar` | Aceita null e aluguel não finalizado, o que depois gera NPE no comparator ou `IllegalStateException` em `totalKmPercorridos`. | `IllegalArgumentException` / `IllegalStateException` | Média | `Objects.requireNonNull(a); if (a.estaEmAndamento()) throw new IllegalStateException("Só aluguéis finalizados.");` |
| 27 | `TelaManutencao.java:133,138` | `lerTipo` / `lerPrioridade` | Entrada inválida vira PREVENTIVA/**ALTA** em silêncio (furando a fila). | `IllegalArgumentException` (já capturada na tela) | Média | `default -> throw new IllegalArgumentException("Prioridade inválida.");` (igual a `MenuUsuarios.lerPerfil`) |
| 28 | `Entrada.java:45` | `decimal` | `NaN`/`Infinity` passam pelo `parseDouble` (**confirmado**). | `NumberFormatException` (laço já existente) | Média | `double d = Double.parseDouble(...); if (!Double.isFinite(d)) throw new NumberFormatException(); return d;` |
| 29 | `Fila.java:34,46,56` | `enfileirar` / `desenfileirar` / `consultarFrente` | Aceita null (inconsistente com FilaPrioridade). Retorna null quando vazia, o que é ambíguo. | `NullPointerException` / `NoSuchElementException` (já importada) | Baixa | `if (estaVazia()) throw new NoSuchElementException("Fila vazia.");` e `Objects.requireNonNull(dado)` |
| 30 | `FilaPrioridade.java:70,79` | `desenfileirar` / `consultarFrente` | Retorna null quando vazia. | `NoSuchElementException` | Baixa | Igual ao #29. `ManutencaoService.atenderProximo` passa a testar `estaVazia()` antes |
| 31 | `Lista.java:34,47,112` | `adicionar` / `inserir` / `remover(T)` | Aceita null. `remover` devolve `false` em silêncio (VeiculoService ignora o retorno). | `NullPointerException` | Baixa | `Objects.requireNonNull(elemento, "Elemento é obrigatório.");` |
| 32 | `ListaUsuarios.java:34,49,58` | `anexar` / `buscarPor*` | `anexar(null)` provoca NPE depois, em `buscarPorId`. As buscas retornam null. | `NullPointerException` | Baixa | `Objects.requireNonNull(usuario)` |
| 33 | `CategoriaService.java:29,36` / `VeiculoService.java:103` / `ManutencaoService.java:191,195` | `buscarPorId/Nome/Placa`, `proximoDaFila`, `atenderProximo` | Retornam null para "não existe", e quem chama tem que lembrar de testar (a TelaVeiculo faz a conversão para `IllegalArgumentException`). | `RegraNegocioException` | Baixa | Criar `buscarObrigatorio(...)` que lança `RegraNegocioException("… não encontrado: " + x)` (padrão de `ReservaService.buscarPorId`) |
| 34 | `ReservaService.java:108` / `ManutencaoService.java:75` / `AluguelRepository.java:37` | consultas de período/placa | Argumentos null viram `false`/`empty` em silêncio (falha silenciosa). | `IllegalArgumentException` | Baixa | `Objects.requireNonNull` nos parâmetros |
| 35 | `PrioridadeManutencao.java:22` / `ManutencaoService.java:147` | `aPartirDeKm` / `identificarNecessidades` | `limiteKm ≤ 0` não é validado. | `IllegalArgumentException` | Baixa | `if (limite <= 0) throw new IllegalArgumentException(...)` |
| 36 | `AluguelService.java:40`, `ReservaService.java:29`, `ManutencaoService.java:38`, `DisponibilidadeService.java:26` | construtores | Dependências null só falham mais tarde. | `NullPointerException` | Baixa | `this.veiculos = Objects.requireNonNull(veiculos);` |

## 5. Testes JUnit sugeridos (`assertThrows`)

| Achado | Teste | Cenário | Exceção esperada |
|---|---|---|---|
| C1 | `historicoCompletoNaoLancaClassCast` | `new HistoricoAluguel().listarMaisRecentesPrimeiro()` | `assertDoesNotThrow` |
| 1 | `atendenteNaoCadastraVeiculo` | `veiculos.cadastrar(atendente, "AAA1111", …)` | `SecurityException` |
| 1 | `atendenteNaoRemoveVeiculo` | `veiculos.removerPorPlaca(atendente, "ABC1234")` | `SecurityException` |
| 2 | `alterarDadosSemSolicitanteNaoEPublico` / `adminInicialSoUmaVez` | 2ª chamada de `cadastrarAdministradorInicial` | `IllegalStateException` |
| 3 | `naoBloqueiaManutencaoDeVeiculoAlugado` | Retirada, depois `registrarManutencao` | `VeiculoIndisponivelException` |
| 4 | `cancelarReservaNaoLiberaVeiculoAlugado` | 2 reservas, retirada pela 1ª, cancelar a 2ª → status | `assertEquals(ALUGADO, …)` |
| 5 | `cancelarManutencaoIgnoraOutrosVeiculos` | Manutenção em A e B, cancelar A → status de A | `assertEquals(DISPONIVEL, …)` |
| 6 | `atenderProximoNaoAfetaVeiculoAlugado` | km ≥ limite, retirada, `identificarNecessidades`, `atenderProximo` | `VeiculoIndisponivelException` |
| 6 | `identificarNecessidadesNaoDuplica` | Chamar 2× | `assertEquals(1, listarAtivas().tamanho())` |
| 7 | `aluguelNaoFinalizaDuasVezes` | `finalizar` 2× | `IllegalStateException` |
| 7 | `aluguelRejeitaKmMenorNoModelo` | `finalizar(agora, kmRetirada - 1, null)` | `IllegalArgumentException` |
| 8 | `hodometroNaoRetrocede` | `atualizarQuilometragem("ABC1234", 10)` | `RegraNegocioException` |
| 9 | `retiradaAntecipadaNaoSobrepoeReservaDeOutro` | Reserva do cliente A dia 20–21, de B dia 15–16, A retira no dia 11 | `VeiculoIndisponivelException` |
| 10 | `retiradaExigeCpfValido` | `registrarRetirada("ABC1234", "  ", …)` e `"123"` | `RegraNegocioException` |
| 10 | `reservaExigeCpfValido` | `reservar(..., "", …)` | `RegraNegocioException` |
| 11 | `reservaNaoPodeSerNoPassado` | Início = agora − 1 dia | `RegraNegocioException` |
| 12 | `disponibilidadeRejeitaPeriodoInvertido` | `estaDisponivel(p, FIM, INICIO)` e `(p, null, null)` | `IllegalArgumentException` |
| 13 | `naoConcluiManutencaoNaoIniciada` | `concluir` de uma AGENDADA | `RegraNegocioException` |
| 14 | `reservaCanceladaNaoVoltaAtiva` | `setStatus(CANCELADA)` e depois `setStatus(ATIVA)` | `IllegalStateException` |
| 15 | `manutencaoExigeTipoEPrioridade` / `naoDuplicaManutencaoAtiva` | `tipo` null; 2× para a mesma placa | `RegraNegocioException` |
| 16 | `cadastroRejeitaPlacaInvalida` / `…DiariaNaN` / `…AnoInvalido` / `…ModeloEmBranco` | `"12-ABC"`, `Double.NaN`, `1800`, `" "` | `RegraNegocioException` |
| 17 | `veiculoExigeCategoria` / `setterRejeitaDiariaNegativa` | `new Veiculo(..., null, ...)`; `setValorDiaria(-1)` | `NullPointerException` / `IllegalArgumentException` |
| 18 | `listarRetornaCopia` | `listar().adicionar(dup)`, depois `totalVeiculos()` | `assertEquals(1, …)` |
| 19 | `usuarioExigePerfil` | `new Usuario(1, "a", "a@x.com", "123456", null)` | `NullPointerException` |
| 20 | `emailComDuasArrobasEInvalido` | `cadastrar("X", "a@@b", …)` | `IllegalArgumentException` |
| 21 | `categoriaDuplicadaIgnoraCaixa` | `"SUV"` e depois `"suv"` | `RegraNegocioException` |
| 22 | `categoriaExigeNome` | `new Categoria(1, " ", "")` e `setNome(null)` | `IllegalArgumentException` |
| 23 | `clienteRejeitaCpfInvalido` / `…CnhInvalida` / `…EmailInvalido` | `"111.111.111-11"`, `"12"`, `"x"` | `IllegalArgumentException` |
| 24 | `aluguelRejeitaPrevistaAntesDaRetirada` | prevista = retirada − 1h | `IllegalArgumentException` |
| 25 | `reservaModeloRejeitaFimAntesInicio` / `manutencaoModeloRejeitaFimAntesInicio` | Construtores com fim < início | `IllegalArgumentException` |
| 26 | `historicoRejeitaAluguelEmAndamento` | `registrar(aluguelNaoFinalizado)` | `IllegalStateException` |
| 27 | `lerPrioridadeInvalidaLanca` | Entrada `"9"` via `Scanner` de `String` | `IllegalArgumentException` |
| 28 | `decimalRejeitaNaN` | Entrada `"NaN\n10\n"` → retorna 10 | `assertEquals(10.0, …)` |
| 29–30 | `filaVaziaLanca` / `filaPrioridadeVaziaLanca` / `filaRejeitaNull` | `desenfileirar()` com a fila vazia; `enfileirar(null)` | `NoSuchElementException` / `NullPointerException` |
| 31–32 | `listaRejeitaNull` / `listaUsuariosRejeitaNull` | `adicionar(null)`; `anexar(null)` | `NullPointerException` |
| 33 | `buscarCategoriaInexistenteLanca` / `buscarVeiculoObrigatorioLanca` | id 999; placa `"ZZZ9999"` | `RegraNegocioException` |
| 34–36 | `consultaPeriodoNullLanca` / `limiteKmZeroLanca` / `servicoExigeDependencias` | `existeReservaAtivaNoPeriodo(null, …)`; `aPartirDeKm(5, 0)`; `new ReservaService(null, m)` | `IllegalArgumentException` / `NullPointerException` |

## 6. Contratos que mudam com as correções

Três correções mudam contratos que o código atual já usa:

- **#13** quebra o teste `manutencaoBloqueiaReservaETransitaParaConcluida`, que conclui direto uma manutenção AGENDADA.
- **#1** muda a assinatura de `VeiculoService.cadastrar`, que o `Cenario` do teste chama sem usuário.
- **#29/#30** alteram o retorno de `atenderProximo`, que hoje devolve null.

Para cada uma, é preciso decidir entre ajustar o teste ou manter uma sobrecarga compatível.

## 7. Status dos achados

Legenda: ✅ Corrigido · ⏳ Pendente · ➖ Não aplicável / observação.

Pré-requisito: o `pom.xml` começava com uma quebra de linha antes de `<?xml`, e
o Maven recusava o arquivo ("Non-parseable POM"). Corrigido em `fd3ba66` para
permitir rodar `mvn test`.

| Achado | Etapa | Status | Commit | Teste que cobre |
|---|---|---|---|---|
| C1 | 1 | ✅ Corrigido | `fd32002` | `ModelValidacaoTest.historicoCompletoNaoLancaClassCast` |
| C2 | 5 | ✅ Corrigido (ConsoleMenu.executarProtegido + capturas nas telas) | `776e3b6` | `UiEntradaTest.executarProtegidoNaoPropagaExcecao` + teste de fumaça do console |
| C3 | 5 | ✅ Corrigido; revisto na 2ª rodada: `Entrada` lança `EntradaEncerradaException`, tratada só em `App.main` (o catch central a relança) | `776e3b6`, `5999696` | `UiEntradaTest.entradaEncerradaLancaExcecao`, `entradaEncerradaNoMeioDeInteiroNaoEntraEmLaco`, `executarProtegidoNaoCapturaEntradaEncerrada` |
| C4 | 5 | ✅ Corrigido junto com #10 (validação de CPF nos serviços) | `894c6b1` | `ServicosRegrasTest.retiradaExigeCpfValido` |
| C5 | 5 | ✅ Corrigido (Enter vazio no nome cancela) | `776e3b6` | teste de fumaça (e-mail inválido → pede de novo) |
| #1 | 4 | ✅ Corrigido (ordenar exige CONSULTAR_VEICULOS; remover exige EDITAR_VEICULO) | `894c6b1` | `ServicosRegrasTest.atendenteNaoCadastraVeiculo`, `atendenteNaoRemoveVeiculo`, `atendenteOrdenaMasAdminRemove` |
| #2 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.alterarDadosSemSolicitanteNaoEPublico`, `adminInicialSoUmaVez` |
| #3 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.naoBloqueiaManutencaoDeVeiculoAlugado` |
| #4 | 4 | ✅ Corrigido (sem exceção: o status só muda quando a transição é válida) | `894c6b1` | `ServicosRegrasTest.cancelarReservaNaoLiberaVeiculoAlugado` |
| #5 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.cancelarManutencaoIgnoraOutrosVeiculos` |
| #6 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.atenderProximoNaoAfetaVeiculoAlugado`, `identificarNecessidadesNaoDuplica`, `identificarNecessidadesIgnoraVeiculoAlugado` |
| #7 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.aluguelNaoFinalizaDuasVezes`, `aluguelRejeitaKmMenorNoModelo`, `aluguelRejeitaDevolucaoAntesDaRetirada` |
| #8 | 2/4 | ✅ Corrigido; tolerância de 1 km removida na 2ª rodada (arredonda antes de comparar) | `894c6b1`, `794c2ba` | `ServicosRegrasTest.hodometroNaoRetrocede`, `hodometroComparaComKmArredondada`, `hodometroAceitaKmIgualAoArredondamento`, `ModelValidacaoTest.hodometroNaoAceitaFracaoMenor` |
| #9 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.retiradaAntecipadaNaoSobrepoeReservaDeOutro` |
| #10 | 4 | ✅ Corrigido (CPF guardado só com dígitos) | `894c6b1` | `ServicosRegrasTest.retiradaExigeCpfValido`, `ServicosRegrasTest.reservaExigeCpfValido`, `ServicosRegrasTest.cpfFormatadoEncontraAReserva` |
| #11 | 4 | ✅ Corrigido (ReservaService ganhou construtor com Clock) | `894c6b1` | `ServicosRegrasTest.reservaNaoPodeSerNoPassado` |
| #12 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.disponibilidadeRejeitaPeriodoInvertido` |
| #13 | 4 | ✅ Corrigido (ManutencaoService.iniciar + opção 8 em TelaManutencao) | `894c6b1` | `ServicosRegrasTest.naoConcluiManutencaoNaoIniciada`, `ServicosRegrasTest.naoCancelaManutencaoJaCancelada`; `IntegracaoRegrasNegocioTest.manutencaoBloqueiaReservaETransitaParaConcluida` |
| #14 | 2 | ✅ Corrigido (Veiculo bloqueia MANUTENCAO→ALUGADO e ALUGADO→ALUGADO) | `ff8b95b` | `ModelValidacaoTest.reservaCanceladaNaoVoltaAtiva`, `ModelValidacaoTest.manutencaoFinalizadaNaoMudaDeStatus`, `ModelValidacaoTest.veiculoEmManutencaoNaoPodeSerAlugado` |
| #15 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.manutencaoExigeTipoEPrioridade`, `ServicosRegrasTest.naoDuplicaManutencaoAtiva` |
| #16 | 4 | ✅ Corrigido (nova classe Placa) | `894c6b1` | `ServicosRegrasTest.cadastroRejeitaPlacaInvalida`, `ServicosRegrasTest.cadastroRejeitaDiariaNaN`, `ServicosRegrasTest.cadastroRejeitaAnoInvalido`, `ServicosRegrasTest.cadastroRejeitaModeloEmBranco` |
| #17 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.veiculoExigeCategoria`, `ModelValidacaoTest.setterRejeitaDiariaNegativa` |
| #18 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.listarRetornaCopia` |
| #19 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.usuarioExigePerfil` |
| #20 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.emailComDuasArrobasEInvalido` |
| #21 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.categoriaDuplicadaIgnoraCaixa` |
| #22 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.categoriaExigeNome` |
| #23 | 2 | ✅ Corrigido (novas classes Cpf e Email) | `ff8b95b` | `ModelValidacaoTest.clienteRejeitaCpfInvalido`, `ModelValidacaoTest.clienteRejeitaCnhInvalida`, `ModelValidacaoTest.clienteRejeitaEmailInvalido`, `ModelValidacaoTest.clienteRejeitaTelefoneInvalido` |
| #24 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.aluguelRejeitaPrevistaAntesDaRetirada` |
| #25 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.reservaModeloRejeitaFimAntesInicio`, `ModelValidacaoTest.manutencaoModeloRejeitaFimAntesInicio` |
| #26 | 2 | ✅ Corrigido | `ff8b95b` | `ModelValidacaoTest.historicoRejeitaAluguelEmAndamento` |
| #27 | 5 | ✅ Corrigido | `776e3b6` | `UiEntradaTest.lerPrioridadeInvalidaLanca`, `UiEntradaTest.lerTipoInvalidoLanca` |
| #28 | 5 | ✅ Corrigido | `776e3b6` | `UiEntradaTest.decimalRejeitaNaN` |
| #29 | 3 | ✅ Corrigido | `bb8f3cd` | `EstruturasTest.filaVaziaLanca`, `filaRejeitaNull` |
| #30 | 3 | ✅ Corrigido (atenderProximo agora lança RegraNegocioException com a fila vazia) | `bb8f3cd` | `EstruturasTest.filaPrioridadeVaziaLanca`, `filaRejeitaNull` |
| #31 | 3 | ✅ Corrigido | `bb8f3cd` | `EstruturasTest.listaRejeitaNull` |
| #32 | 3 | ✅ Corrigido (buscarPorId/Email seguem retornando null: o ServicoUsuario converte em exceção) | `bb8f3cd` | `EstruturasTest.listaUsuariosRejeitaNull` |
| #33 | 4 | ✅ Corrigido (CategoriaService.buscarPorId lança; VeiculoService.buscarObrigatorio novo; buscarPorPlaca/buscarPorNome seguem opcionais; fila vazia em `bb8f3cd`) | `894c6b1` | `ServicosRegrasTest.buscarCategoriaInexistenteLanca`, `ServicosRegrasTest.buscarVeiculoObrigatorioLanca`, `ServicosRegrasTest.filaDeManutencaoVaziaLanca` |
| #34 | 4 | ✅ Corrigido (ReservaService.buscarReservaAtiva segue devolvendo Optional.empty) | `894c6b1` | `ServicosRegrasTest.consultaPeriodoNullLanca` |
| #35 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.limiteKmZeroLanca`, `ModelValidacaoTest.limiteKmZeroLancaNaPrioridade` |
| #36 | 4 | ✅ Corrigido | `894c6b1` | `ServicosRegrasTest.servicoExigeDependencias` |

Suíte final: **71 testes, todos passando** (`mvn test`), contra 6 antes da
auditoria. Testes por camada: `ModelValidacaoTest`, `ServicosRegrasTest`,
`EstruturasTest`, `UiEntradaTest`, além do `IntegracaoRegrasNegocioTest`.

### 2ª rodada (branch `fix/auditoria-excecoes`)

| Item | Status | Commit | Teste que cobre |
|------|--------|--------|-----------------|
| A1 – hodômetro sem tolerância | ✅ | `794c2ba` | `ServicosRegrasTest.hodometroComparaComKmArredondada`, `hodometroAceitaKmIgualAoArredondamento`, `ModelValidacaoTest.hodometroNaoAceitaFracaoMenor` |
| A2 – `EntradaEncerradaException` no lugar de `System.exit` | ✅ | `5999696` | `UiEntradaTest` (3 testes novos) |
| A3a – devolução respeita reserva ativa | ✅ | `1ae8818` | `ServicosRegrasTest.devolucaoComReservaFuturaDeixaReservado`, `devolucaoSemReservaDeixaDisponivel` |
| A3b – fim da manutenção respeita reserva ativa | ✅ | `1ae8818` | `ServicosRegrasTest.concluirManutencaoRestauraReservado`, `cancelarManutencaoRestauraReservado`, `concluirManutencaoSemReservaRestauraDisponivel` |
| A3c – `model/Perfil.java` removido | ✅ | `1ae8818` | compilação (não havia referências) |
| A4 – `Clock` só nos testes | ✅ verificado | — | ver decisão 16 |

Suíte após a 2ª rodada: **82 testes, todos passando**.

## 8. Decisões tomadas durante a correção

Contratos definidos no pedido de correção (seção 6):

- **#1**: `VeiculoService.cadastrar/removerPorPlaca/ordenar` recebem o `Usuario` solicitante como 1º parâmetro. A assinatura antiga foi removida.
- **#2**: as sobrecargas sem solicitante ficaram `private`, e foi criado `cadastrarAdministradorInicial`.
- **#13**: criado `ManutencaoService.iniciar(id)`. `concluir` exige EM_ANDAMENTO. Nova opção "8 - Iniciar manutenção" na TelaManutencao.
- **#29/#30**: `atenderProximo`/`proximoDaFila` lançam `RegraNegocioException("Fila de manutenção vazia.")`.

Decisões tomadas pelo executor:

1. **pom.xml**: a quebra de linha antes de `<?xml` foi removida (`fd3ba66`). Sem isso, o `mvn test` não rodava.
2. **Permissões do #1**: `cadastrar` exige CADASTRAR_VEICULO, `removerPorPlaca` exige EDITAR_VEICULO e `ordenar` exige CONSULTAR_VEICULOS (é uma consulta do US02; o ATENDENTE continua podendo ordenar). "Atualizar": o VeiculoService não tem operação de edição iniciada pelo usuário. `atualizarStatus`/`atualizarQuilometragem` são chamadas internas de outros serviços (VeiculoPort) e não receberam solicitante.
3. **`removerPorPlaca` virou `void`**: retornava sempre `true`, já que as falhas são exceções.
4. **Exceções do model**: o model lança `IllegalArgumentException`/`IllegalStateException`, porque `RegraNegocioException` fica no pacote service. Os serviços validam antes e lançam `RegraNegocioException`.
5. **Hodômetro (#8)** (revisto na 2ª rodada, A1): não há tolerância. O serviço arredonda a km atual (`Math.round`) **antes** de comparar; km nova menor que a arredondada → `RegraNegocioException`. Km igual ao arredondamento é aceita sem retroceder o valor fracionário guardado. O model (`Veiculo.setQuilometragemAtual`) recusa qualquer valor menor (`IllegalArgumentException`).
6. **Transições do Veiculo (#14)**: só as transições perigosas ficaram bloqueadas (MANUTENCAO→ALUGADO e ALUGADO→ALUGADO). As demais continuam permitidas, porque os serviços as usam de forma legítima (reservas múltiplas, encaminhamento na devolução).
7. **CPF (#10)**: o CPF é validado com dígito verificador e guardado só com dígitos, para que "529.982.247-25" e "52998224725" encontrem a mesma reserva e o mesmo histórico.
8. **ReservaService (#11)**: ganhou um construtor com `Clock`, como o AluguelService, para os testes com data fixa.
9. **Liberação do veículo (#4/#5)**: `cancelar` (reserva e manutenção) e `concluir` só devolvem DISPONIVEL se o veículo estiver no status correspondente (RESERVADO ou MANUTENCAO) e sem outra reserva ou manutenção ativa.
10. **`encaminharParaManutencao`**: não cria uma 2ª manutenção se já houver uma ativa para a placa (consistente com #6/#15). Apenas bloqueia o veículo.
11. **`atenderProximo` com veículo alugado (#6)**: lança `VeiculoIndisponivelException` e mantém a manutenção na fila.
12. **EOF (C3)** (revisto na 2ª rodada, A2): `Entrada` lança `EntradaEncerradaException` (unchecked, pacote `ui`). `ConsoleMenu.executarProtegido` a relança explicitamente antes do `catch (RuntimeException)`, o que evita o laço infinito, e só `App.main` a trata, imprimindo "Entrada encerrada. O programa foi finalizado." e saindo com código 0. Não há mais `System.exit` no projeto.
13. **C4**: foi resolvido na etapa 4 junto com o #10, porque a correção é nos serviços.
14. **Fila vazia (#29/#30)**: a adaptação de `atenderProximo`/`TelaManutencao` foi feita na etapa 3, para o console não quebrar entre etapas.
15. **Status do relatório**: as tabelas originais (seções 1–6) foram preservadas sem alteração. O andamento fica nesta seção 7, atualizada em um commit `docs:` após cada etapa.
16. **Relógio (A4)**: o `Clock` injetável existe só em `AluguelService` e `ReservaService`; os construtores usados em produção (`App`) delegam para `Clock.systemDefaultZone()`, e só os testes passam relógio fixo. `ManutencaoService` (registro de manutenção encaminhada e de necessidades) e os construtores de `Reserva`/`Manutencao` usam `LocalDateTime.now()` direto, ou seja, o relógio do sistema: o comportamento de produção é o mesmo. Não foi injetado `Clock` neles porque nenhum teste depende dessas datas.
17. **Status após devolução/manutenção (A3)**: `ReservaPort` ganhou `existeReservaAtiva(placa)` (qualquer reserva ATIVA, presente ou futura). Na devolução a ordem é: manutenção necessária ou ativa → MANUTENCAO; reserva ativa → RESERVADO; senão DISPONIVEL. O `ManutencaoService` recebe o `ReservaPort` por setter (`conectarReservas`), porque o `ReservaService` já depende do `ManutencaoService` pelo construtor. Sem a conexão, o comportamento é o antigo (DISPONIVEL); `App` e os testes fazem a conexão.

Testes existentes alterados (`IntegracaoRegrasNegocioTest`):

- O `Cenario` cria um ADMINISTRADOR (via `cadastrarAdministradorInicial`) e o passa a `veiculos.cadastrar`.
- O `Cenario` usa um `ReservaService` com relógio fixo em 28/10/2026: as datas do teste (01/11/2026) já estão no passado e seriam recusadas pelo #11.
- Os clientes `"cliente"`/`"outro"` viraram CPFs válidos (#10).
- `manutencaoBloqueiaReservaETransitaParaConcluida` chama `iniciar()` antes de `concluir()` (#13).
- `usuarioAutenticaEProtegeUltimoAdministrador` usa `cadastrarAdministradorInicial` (#2).

Observações fora do escopo do relatório (não alteradas):

- Manutenção "imediata" (sem datas) não bloqueia períodos em `temManutencaoAtivaNoPeriodo`; o bloqueio é feito pelo status MANUTENCAO.
- ~~Devolução e fim de manutenção ignoravam reservas ativas~~ e ~~`model/Perfil.java` vazio~~: resolvidos na 2ª rodada (A3).

## 9. Interface gráfica (JavaFX): exceção → Alert

Toda ação das telas passa por `TratadorErros.executar(...)`. A tradução fica em
`ClassificadorErros` (testada sem tela em `ApresentacaoTest`). Exceções vindas de
handlers do FXML (`RuntimeException(InvocationTargetException(...))`) são desembrulhadas
antes da classificação. Além disso, `Thread.setDefaultUncaughtExceptionHandler` mostra um
Alert para qualquer exceção que escape, fora do pulso de layout (`Platform.runLater`).

| Exceção | Tipo de Alert | Título | Mensagem |
|---------|---------------|--------|----------|
| `VeiculoIndisponivelException` | WARNING | Veículo indisponível | mensagem da exceção |
| `RegraNegocioException` | WARNING | Operação não realizada | mensagem da exceção |
| `IllegalArgumentException` (inclui `NumberFormatException` e a validação prévia de `Campos`) | ERROR | Dados inválidos | mensagem da exceção |
| `IllegalStateException` | ERROR | Operação não permitida | mensagem da exceção |
| `SecurityException` | ERROR | Sem permissão | mensagem da exceção |
| qualquer outra `RuntimeException` / `Throwable` | ERROR | Erro inesperado | `NomeDaClasse: mensagem` (stack trace no terminal) |

Mensagem vazia vira "Sem detalhes adicionais.". Se o próprio Alert falhar, a mensagem vai
para o stderr. Nenhum caso fecha a janela.

### Decisões da interface gráfica

1. **Permissões**: a GUI espelha o `ConsoleMenu`. Como o ADMINISTRADOR não tem
   VERIFICAR_DISPONIBILIDADE/REALIZAR_RESERVA/REGISTRAR_*, ele não vê Disponibilidade, Reservas
   e Aluguéis (igual ao console). As permissões não foram alteradas.
2. **Histórico de aluguéis**: fica como aba da tela de Aluguéis, sem exigir CONSULTAR_HISTORICO,
   como no console (`TelaAluguel`); caso contrário, nenhum perfil que acessa Aluguéis o veria.
3. **"Remover usuário"** = `ServicoUsuario.desativar` (não há exclusão no serviço). O botão
   fica desabilitado para o próprio usuário e para contas já desativadas.
4. **Login**: depois da 3ª falha, um aviso é mostrado e a janela fecha, como o console encerra.
5. **Manutenção pela GUI** é registrada como imediata (sem datas de início e fim), a forma mais
   simples; entra como AGENDADA e o botão Iniciar fica disponível.
6. **Categoria**: o diálogo "Nova…" só aparece para quem pode cadastrar veículo
   (`CategoriaService.cadastrar` não recebe solicitante).
7. **Métodos novos nos serviços**, só de leitura e com testes (`ConsultasGuiTest`):
   `ServicoUsuario.possuiUsuarios`, `CategoriaService.listarTodas`,
   `AluguelService.listarEmAndamento/totalKmPercorridos`, `ManutencaoService.listarFilaPrioridade`
   e `ServicoDashboard.indicadores` (record `Indicadores`; `montar` passou a usá-lo, com o mesmo texto).
8. **Composição**: `Composicao` (pacote raiz) monta os serviços para o console e a GUI;
   `App` passou a usá-la, sem mudar o comportamento do console.
9. **Hora**: o `CampoDataHora` usa hora cheia (Spinner 0–23), como pedido (DatePicker + Spinner de hora).
10. **Sucesso** é mostrado num Label da própria tela, não em Alert, para não interromper o fluxo;
    erros sempre em Alert.
11. **Testes da GUI**: TestFX 4.0.18 + Monocle 21.0.2 em modo headless (propriedades no
    surefire). `FxmlCarregamentoTest` carrega todos os FXML para os dois perfis e
    `FluxoGuiTest` faz login → cadastrar veículo → consultar disponibilidade, além de perfil,
    erros e tentativas de login. Por isso o roteiro manual `docs/ROTEIRO_TESTE_GUI.md` não foi
    necessário.


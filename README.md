# Sistema de Controle de Veículos e Disponibilidade

Projeto desenvolvido para a disciplina de Estruturas de Dados e Linguagem de Programação.

## Objetivo

Desenvolver um sistema para controle de veículos de uma locadora,
permitindo cadastro, consulta, reservas, controle de disponibilidade,
quilometragem, manutenção e histórico de aluguéis.

## Funcionalidades principais

- Cadastro de veículos
- Controle de disponibilidade
- Controle de reservas
- Bloqueio para manutenção
- Registro de quilometragem
- Histórico de aluguéis
- Pesquisa e ordenação da frota
- Identificação de veículos que necessitam manutenção

## Tecnologias

- Java
- JavaFX (interface gráfica) e Maven
- JUnit 5, TestFX e Monocle (testes)
- Figma
- Jira
- UML
- Git/GitHub

## Como executar

Requisitos: **JDK 21 ou superior** (o projeto compila com `release 21`; testado com JDK 25) e
**Maven 3.9+**. O JavaFX 21 é baixado pelo Maven, não precisa instalar à parte.

| Interface | Comando | Classe |
|-----------|---------|--------|
| Gráfica (JavaFX) | `mvn javafx:run` | `br.edu.ifba.controleveiculos.ui.fx.AppFX` |
| Console | `mvn compile exec:java` | `br.edu.ifba.controleveiculos.App` |
| Testes | `mvn clean test` | JUnit 5 + TestFX/Monocle em modo headless (nenhuma janela é aberta) |

Na IDE, rode `br.edu.ifba.controleveiculos.ui.fx.Launcher` para a interface gráfica (o
`Launcher` existe porque o projeto não é modular e o JavaFX fica no classpath) ou `App` para o console.

Os dados ficam só em memória. No primeiro uso, as duas interfaces pedem a criação do
administrador inicial; depois é só entrar com o e-mail e a senha cadastrados.

## Interface gráfica

### Estrutura do pacote `ui`

```
br.edu.ifba.controleveiculos
├── Composicao            monta e liga os serviços (usada pelo console e pela GUI)
└── ui
    ├── (console)         App/ConsoleMenu, MenuLogin, Tela*
    └── fx
        ├── AppFX, Launcher        ponto de entrada JavaFX
        ├── Navegacao              troca de telas e carregamento de FXML
        ├── FabricaControllers     ControllerFactory (injeta os serviços em cada controller)
        ├── Sessao                 usuário logado
        ├── TratadorErros          exceção -> Alert (nenhuma exceção fecha a janela)
        ├── ClassificadorErros     mapeamento exceção -> tipo/título/mensagem (sem JavaFX)
        ├── PermissoesUi, Tela     menu e ações visíveis por perfil
        ├── RegrasAcoes            botões habilitados conforme o status da linha
        ├── Formatos, Campos       formatação pt-BR e validação prévia dos campos
        ├── CampoDataHora, Dialogos, Tabelas, CriterioOrdenacao, ControleTentativas
        └── controller             um controller por tela
src/main/resources/br/edu/ifba/controleveiculos/ui/fx/
        *.fxml, estilo.css, icone.png
```

### Telas

| Tela | O que faz | Perfil |
|------|-----------|--------|
| Configuração inicial | Aparece só quando não há usuários; cria o administrador. | — |
| Login | E-mail e senha; Enter confirma; 3 tentativas e o programa fecha. | — |
| Layout principal | Menu lateral por perfil, barra superior com nome/perfil e botão **Sair**. | todos |
| Dashboard | Cartões com total, disponíveis, reservados, alugados, em manutenção e reservas; botão Atualizar. | todos |
| Veículos | Tabela da frota, ordenação por critério; cadastro (com nova categoria) e remoção com confirmação. | consulta: todos; cadastro/remoção: administrador |
| Disponibilidade | Data + hora de início e fim, consulta e tabela dos veículos livres. | atendente |
| Reservas | Reservar por CPF, placa e período; tabela com status; cancelar a selecionada. | atendente |
| Aluguéis | Abas Retirada (com ou sem reserva), Devolução (resultado com km, atraso e manutenção) e Histórico (total de km). | atendente |
| Manutenção | Ativas com Iniciar/Concluir/Cancelar, registro, fila de prioridade com "Atender próximo" e "Identificar necessidades". | administrador |
| Usuários | Cadastrar, alterar dados/perfil e remover (desativar) contas. | administrador |

Os perfis seguem as mesmas permissões do console (`PerfilUsuario`): o atendente não vê
Usuários, Manutenção nem o cadastro de veículos; o administrador não vê as telas de atendimento.

Datas no formato `dd/MM/yyyy HH:mm`, valores em reais (`R$ 1.234,50`). Ações destrutivas
(remover veículo, cancelar reserva/manutenção, remover usuário) pedem confirmação, e Esc fecha
qualquer diálogo.

## Equipe

- Guilherme Pereira Bacelar
- Henrique Barbosa Ferrão
- Mateus Oliveira de Araujo
- Rodolfo Gonçalves
- Mateus Rodrigues França de Almeida

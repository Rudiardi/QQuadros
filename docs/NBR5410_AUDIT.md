# Auditoria técnica preliminar — ABNT NBR 5410

Data da auditoria: 13/12/2026  
Repositório: `Rudiardi/QQuadros`  
Branch de trabalho: `fix/nbr5410-preliminary-safety`

## Conclusão

**O QQuadros não está integralmente conforme à ABNT NBR 5410 e não deve declarar conformidade normativa.** O código existente implementa pré-dimensionamentos úteis para estudo, mas não contém dados de entrada, métodos, verificações e evidências suficientes para uma avaliação completa de uma instalação elétrica de baixa tensão.

A edição encontrada no catálogo da ABNT durante esta auditoria é a **ABNT NBR 5410:2004 — Versão Corrigida:2008**. A consulta e validação de requisitos deve ser feita na publicação oficial e licenciada da ABNT, incluindo eventuais erratas, emendas ou revisão publicada posteriormente.

## Evidências observadas no código

### 1. Dimensionamento de condutores — incompleto

O motor `ElectricalCalculator` usa uma tabela curta e aproximada para cobre/PVC, método B1, 30 °C, sem agrupamento. Antes desta alteração, a tabela incluía 1,0 mm² e podia selecionar essa seção para circuitos de baixa corrente. Também limitava a corrente à última linha da tabela sem sinalizar claramente que a corrente excedia o intervalo disponível.

Dados ainda ausentes para um dimensionamento normativo:
- método de instalação efetivamente utilizado;
- material do condutor e tipo/temperatura de isolação com tabelas correspondentes;
- temperatura ambiente e fatores de correção;
- agrupamento e número de circuitos/condutores carregados;
- conteúdo harmônico e condições especiais do neutro;
- verificação separada de fase, neutro e proteção (PE);
- seção mínima conforme a utilização e condições mecânicas aplicáveis.

### 2. Queda de tensão — incompleta

O cálculo usa um limite interno fixo de 4% para todos os casos e uma aproximação resistiva simplificada. Não modela adequadamente todos os trechos entre origem e ponto de utilização, nem distingue os limites aplicáveis conforme a origem/estrutura da instalação. A ausência de comprimento não pode ser interpretada como aprovação.

### 3. Proteção contra sobrecarga — incompleta

A sugestão atual compara corrente de projeto, corrente nominal do disjuntor e ampacidade indicativa. Não demonstra todas as condições de coordenação exigidas entre corrente de projeto, corrente nominal/ajuste da proteção, capacidade de condução e corrente convencional de atuação.

### 4. Curto-circuito e capacidade de interrupção — não implementados como verificação completa

Não há cálculo validado da corrente de curto-circuito presumida nos pontos relevantes, verificação da capacidade de interrupção do dispositivo, energia passante (I²t), suportabilidade térmica do condutor ou coordenação completa entre proteção e condutor.

### 5. Choque elétrico, aterramento e seccionamento automático — não verificados

O projeto não coleta ou verifica de forma suficiente o esquema de aterramento (TN/TT/IT), impedância de laço/condições de falta, tempos de seccionamento, continuidade dos condutores de proteção, equipotencialização e coordenação dos dispositivos diferenciais-residuais.

### 6. Dados dos dispositivos — insuficientes para validação

O modelo possui corrente nominal e curva de disparo para alguns dispositivos, mas não contém um conjunto completo e validado de dados de fabricante, capacidade de interrupção, características de disparo/energia passante e coordenação para cada referência real.

### 7. Documentação e rastreabilidade — insuficientes para declarar conformidade

O relatório deve distinguir dado informado, valor calculado, hipótese, estimativa, pendência e verificação aprovada/reprovada. Um circuito sem dados suficientes deve ficar como **não verificado**, nunca como aprovado.

## Adequações aplicadas nesta branch

1. Removida a linha de 1,0 mm² da tabela simplificada usada pelo motor de circuitos.
2. Aplicado piso preliminar de seção para circuitos fixos em cobre: 1,5 mm² para iluminação e 2,5 mm² para os demais usos representados. A aplicação real ainda precisa ser validada conforme tipo de circuito, condutor e condições de instalação.
3. Adicionado sinalizador quando a corrente de projeto excede o limite superior da tabela aproximada.
4. Bloqueada a recomendação automática de disjuntor quando a corrente ultrapassa o intervalo coberto pela tabela.
5. Adicionado sinalizador explícito quando a queda de tensão não foi avaliada (comprimento ausente/inválido ou fora do alcance da tabela).
6. A tela de resultados agora identifica o cálculo como **pré-dimensionamento**, lista verificações ausentes e não afirma que o circuito está “adequado à NBR 5410”.
7. A aplicação automática dos ajustes é bloqueada se qualquer circuito ultrapassar o limite da tabela simplificada.
8. Adicionados testes JVM para os pisos de seção, limite superior da tabela e ausência de comprimento.

## Pendências obrigatórias antes de qualquer alegação de conformidade

- Obter e mapear os requisitos completos da edição vigente da norma a partir de cópia oficial licenciada.
- Criar modelo de dados completo da instalação e dos métodos de referência.
- Implementar tabelas de capacidade de condução por método, material, isolação, temperatura e número de condutores carregados, com fonte, edição e rastreabilidade.
- Implementar fatores de correção e critérios de seção mínima por aplicação.
- Implementar verificação de sobrecarga completa e coordenação de proteção.
- Implementar curto-circuito, capacidade de interrupção, I²t e suportabilidade térmica.
- Implementar proteção contra choque elétrico, aterramento, PE, equipotencialização, seccionamento automático e DR.
- Implementar queda de tensão por trechos, com condições e limites corretos para o tipo de instalação.
- Implementar verificações específicas de locais e aplicações especiais quando o escopo do produto as incluir.
- Criar suíte de testes com casos de referência revisados por profissional habilitado, além de testes de integração, regressão e exportação.
- Fazer revisão independente por engenheiro eletricista habilitado antes de disponibilizar qualquer selo ou declaração de conformidade.

## Status de validação desta branch

As alterações de código e os novos testes foram enviados à branch indicada. **A compilação Gradle, a execução dos testes JVM e o APK Release ainda precisam ser executados pelo GitHub Actions ou em ambiente Android/Gradle.** Não há evidência de build bem-sucedido nesta auditoria.

## Referências consultadas

- Catálogo oficial da ABNT: https://www.abntcatalogo.com.br/ — entrada ABNT NBR 5410:2004 Versão Corrigida:2008.
- Requisitos de proteção contra sobrecorrentes consultados para orientação: ABNT NBR 5410, seção 5.3.
- Requisitos de seção dos condutores consultados para orientação: ABNT NBR 5410, seção 6.2.6.

Este documento é uma auditoria de software e não substitui a norma oficial, projeto elétrico, inspeção, ensaios, laudo ou responsabilidade técnica.

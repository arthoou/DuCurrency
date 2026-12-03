# DuCurrency

Mod para **NeoForge 1.21.1** que mantém um saldo individual e persistente em
Du$ para cada jogador. Todo jogador começa com `Du$ 0`. O saldo é consultado
pelo Paybro no telefone; não há contador sobre a barra de fome.

## Pagamentos

As operações dos jogadores são realizadas pelo Paybro. Os comandos antigos
não são registrados. O item do painel administrativo continua disponível.
DuCommerce e Paybro compartilham o mesmo saldo e registram compras e
transferências no extrato persistente do DuCurrency.

A API `CurrencyBankApi` oferece saldo, transferência com identificador de
operação e histórico. O extrato retém as 10.000 transações mais recentes do
servidor. O formato anterior dos saldos permanece compatível.

Somente valores inteiros são aceitos, por exemplo `25`. Valores como `25,50`
ou `25.50` são rejeitados.

## Compilar

Requer Java 21:

```powershell
.\gradlew.bat build
```

O arquivo final será criado em `build/libs/`.
As APIs de Balm e Waystones usadas pela integração opcional são baixadas
durante a compilação, com versões e hashes fixos; seus JARs não são incluídos
no repositório nem dentro do mod final.

## Painel administrativo

O item `ducurrency:admin_panel` fica em uma aba criativa exclusiva. Staff com
permissão nível 2 pode clicar com o botão direito para visualizar jogadores
online e offline, buscar nomes, definir, adicionar, remover e transferir saldos.

## Licença

Copyright (c) 2026 arthou. Todos os direitos reservados. Consulte `LICENSE`.

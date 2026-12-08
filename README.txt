SMPCore 1.0 - plugin para Paper 1.21.11 (loja, venda, homes, kits com missoes, ranks, painel e picareta 3x3)

COMO TRANSFORMAR EM .JAR (mesmo caminho que voce ja fez com o mod)
1) Crie um repositorio novo no GitHub (ex.: smpcore) e envie TODO o conteudo desta pasta
   (src, build.gradle, settings.gradle e a pasta .github). Envie os ARQUIVOS, nao o zip.
2) Aba Actions: espere o build ficar verde (se ficar vermelho, mande o erro para o Claude).
3) Abra a execucao do topo, baixe o artefato "smpcore-jar", extraia e pegue o SMPCore-1.0.0.jar.
4) Coloque o .jar na pasta  plugins  do servidor e ligue (ou de /reload confirm... o ideal e reiniciar).

COMANDOS
  /shop (/loja)          loja com 7 categorias (clique para comprar)
  /sell (/vender)        abre o menu: coloque os itens e FECHE para vender
  /sell hand | /sell all vende o item da mao / tudo que for vendavel
  /money [jogador]       saldo       /pay <jogador> <valor>   (aceita 10k, 1.5m...)
  /sethome [nome]  /home [nome]  /delhome <nome>  /homes
  /kit                   menu de kits e missoes   (ou /kit <nome>)
  /rank                  lista os ranks e beneficios
ADMIN (permissao smp.admin = op)
  /rank set <jogador> <normal|vip|plus|elite>
  /eco <give|take|set> <jogador> <valor>
  /smp reload | save | givepick <jogador>

RANKS (padrao - editavel no config.yml)
  Normal: 2 homes | VIP: 4 homes, +10% venda | PLUS: 6 homes, +25% | ELITE: 10 homes, +50%
  Cada rank VIP+ tem um kit diario proprio. O rank aparece no chat, no tab e acima da cabeca.

PAINEL E NOME
  Painel lateral: Money, Tempo de jogo, Rank, Online. Acima da cabeca: [RANK] Nome [R$ 1,2K].

KITS COM MISSOES
  Kit Netherite Armadura: 3000 pedras + 48 diamantes + 5h de jogo.
  Kit Netherite Armas/Ferramentas: 150 monstros + 16 detritos antigos + R$ 250.000 vendendo.
  (Tudo editavel em config.yml: missoes, kits, itens, encantamentos, recarga.)

PICARETA 3X3
  Vendida na /shop > Especiais. Quebra area 3x3 (Eficiencia V, Fortuna III, inquebravel)
  e se autodestroi 24h depois da compra (configuravel em picareta.horas). O tempo restante
  aparece na descricao do item.

DADOS
  Ficam em plugins/SMPCore/dados.yml (salvo a cada 5 min e ao desligar).
  Config em plugins/SMPCore/config.yml.

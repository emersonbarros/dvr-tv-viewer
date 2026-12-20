# Renovação da sessão do Developer Mode da TV LG

Apps instalados na TV webOS pelo Developer Mode são removidos quando a sessão expira (1000 h).
Um GET em `https://developer.lge.com/secure/ResetDevModeSession.dev?sessionToken=<TOKEN>`
renova a sessão. A requisição vai para a internet, não para a TV, então qualquer aparelho ligado
o tempo todo pode fazê-la.

Aqui ela roda num tablet Android 5.1 com root (Galaxy Tab 10.1), dentro do script de watchdog que
já roda como root e é iniciado no boot pelo SuperSU (`/su/su.d/`). O busybox desse tablet não faz
HTTPS e o Termux atual exige Android 7+, então o GET é feito pelo `LgRenew`, uma classe Java pequena
rodada com `app_process`, que usa a pilha HTTPS do próprio Android.

## Arquivos

| Arquivo               | O que é |
|-----------------------|---------|
| `LgRenew.java`        | Faz o GET e imprime só `HTTP <código> result=<...>` (mais `errorCode`/`errorMsg`) ou `ERR ...`. Nunca imprime o token nem o corpo da resposta. Sai com 0 só com HTTP 200 e `result=success`. `--probe` testa o HTTPS sem token. |
| `build.sh`            | Compila para `build/lg_renew.dex` (precisa de JDK e do `d8` do Android SDK). |
| `watchdog-snippet.sh` | Trecho acrescentado ao watchdog: renova uma vez por dia a partir de `LG_TIME` (04:00) e tenta de novo a cada hora se falhar. Chame `lg_renew_check` logo depois do `sleep` do loop principal. |

**Atenção:** a API responde HTTP 200 até com token inválido
(`{"result":"fail","errorCode":"ERR_005","errorMsg":"Check user session"}`).
Só `"result":"success"` indica renovação.

## Instalação no tablet

```sh
./build.sh
adb push build/lg_renew.dex /data/local/tmp/lg_renew.dex
adb shell "su -c 'cp /data/local/tmp/lg_renew.dex /data/local/lg_renew.dex && chmod 644 /data/local/lg_renew.dex && rm /data/local/tmp/lg_renew.dex'"
```

O token fica na TV, em `/var/luna/preferences/devmode_enabled`. Para copiá-lo da TV para o tablet
sem exibi-lo nem gravá-lo no computador (ajuste o IP da TV):

```sh
ssh -p 9922 -i ~/.ssh/lgtv_webos -o HostKeyAlgorithms=+ssh-rsa -o PubkeyAcceptedAlgorithms=+ssh-rsa \
  prisoner@<IP_DA_TV> 'cat /var/luna/preferences/devmode_enabled' \
  | adb exec-in "su -c 'cat > /data/local/lg_token && chmod 600 /data/local/lg_token'"
```

Teste manual:

```sh
adb exec-out "su -c 'CLASSPATH=/data/local/lg_renew.dex app_process /system/bin LgRenew /data/local/lg_token'"
# esperado: HTTP 200 result=success ...
```

O token muda se o Developer Mode for reinstalado na TV; nesse caso o log mostra `ERR_005` e é preciso
copiar o token de novo. O token nunca vai para o repositório.

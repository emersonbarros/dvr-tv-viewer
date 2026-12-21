# Renovacao diaria da sessao do Developer Mode da TV LG (sem renovar, os apps
# instalados pelo Developer Mode sao removidos apos 1000 h). O GET vai para a
# internet (developer.lge.com), nao para a TV. O busybox nao faz HTTPS, entao
# usa o LgRenew (dex) via app_process, que imprime so "HTTP <codigo> result=..."
# (mais errorCode/errorMsg) ou "ERR ...", nunca o token.
# Uma vez por dia a partir de LG_TIME; se falhar, tenta de novo a cada LG_RETRY s.
LG_TOKEN=/data/local/lg_token       # so o token, uma linha, chmod 600
LG_DEX=/data/local/lg_renew.dex
LG_LOG=$DIR/lg_renew.log
LG_LAST=$DIR/lg_renew.last          # data (AAAAMMDD) da ultima renovacao com result=success
LG_TIME=${LG_TIME:-0400}            # HHMM
LG_RETRY=3600
LG_TRIED=0

lg_log() { echo "$(date '+%Y-%m-%d %H:%M:%S') $*" >> $LG_LOG; }

lg_renew_check() {
    TODAY=$(date +%Y%m%d)
    [ "$(cat $LG_LAST 2>/dev/null)" = "$TODAY" ] && return
    [[ "$(date +%H%M)" < "$LG_TIME" ]] && return
    NOWS=$(date +%s)
    [ $((NOWS - LG_TRIED)) -lt $LG_RETRY ] && return
    LG_TRIED=$NOWS
    if [ ! -s $LG_TOKEN ]; then
        lg_log "ERRO: $LG_TOKEN nao encontrado ou vazio"
        return
    fi
    (
        R=$(CLASSPATH=$LG_DEX app_process /system/bin LgRenew $LG_TOKEN 2>&1 | tail -n 1)
        lg_log "$R"
        # a API responde HTTP 200 ate com token invalido; vale o result=success
        case "$R" in "HTTP 200 result=success"*) echo $TODAY > $LG_LAST ;; esac
    ) &

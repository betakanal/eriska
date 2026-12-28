#!/bin/bash
set -eu
umask 077
cd /root
case "$1" in
 lafix) repo=betakanal/lafix ;;
 ratko) repo=unsidogandon/ratko ;;
 heroku) repo=Heroku-userbot/Heroku ;;
 *) exit 2 ;;
esac
# Migrate the single-mirror configuration before any pacman transaction.
# Keep custom mirror lists on already prepared systems.
mirrors=/etc/pacman.d/mirrorlist
if [ -n "${2:-}" ]; then
 echo "Зеркало Arch Linux: $2"
elif [ ! -f .prepared ] || [ ! -s "$mirrors" ] || [ "$(cat "$mirrors")" = 'Server = https://mirrors.tuna.tsinghua.edu.cn/archlinuxarm/$arch/$repo' ]; then
 mirror_tmp=$(mktemp /etc/pacman.d/eriska-mirrors.XXXXXXXX)
 cat > "$mirror_tmp" <<'SERVERS'
Server = https://de3.mirror.archlinuxarm.org/$arch/$repo
Server = https://mirrors.dotsrc.org/archlinuxarm/$arch/$repo
Server = https://mirrors.ustc.edu.cn/archlinuxarm/$arch/$repo
Server = https://mirrors.tuna.tsinghua.edu.cn/archlinuxarm/$arch/$repo
SERVERS
 chmod 644 "$mirror_tmp"
 mv -f "$mirror_tmp" "$mirrors"
fi
# Every preparation stage leaves a marker on disk: if the app is closed, killed or
# updated halfway, the next start resumes from the stage that did not finish yet.
if [ -f .build-tool ]; then
 tool=$(cat .build-tool)
 case "$tool" in gcc|rust) ;; *) exit 2 ;; esac
 echo "@stage:Восстанавливаем зависимости · $tool"
 umask 022
 pacman -S --noconfirm "$tool"
 rm -f .build-tool
 exit 78
fi
if [ ! -f .prepared ]; then
 umask 022
 exec 9>/root/.eriska-install.lock
 flock -n 9 || { echo 'Установка уже выполняется'; exit 1; }
 # Only the private installer runs pacman here. Do not interrupt a live transaction.
 if [ -e /var/lib/pacman/db.lck ]; then
  for proc in /proc/[0-9]*/comm; do
   if read -r name 2>/dev/null < "$proc" && [ "$name" = pacman ]; then
    echo 'Дождись завершения pacman'; exit 1
   fi
  done
  rm -f /var/lib/pacman/db.lck
 fi
 if [ ! -f .modes-fixed ]; then
  echo '@stage:Проверяем каталоги Arch Linux'
  chmod 755 /usr /etc /var /var/lib /var/cache
  find /usr -type d -perm 0700 -exec chmod 755 {} +
  chmod 1777 /tmp
  touch .modes-fixed
 fi
 if [ ! -f .keys ]; then
  echo '@stage:Настраиваем ключи Arch Linux'
  keys=/etc/pacman.d/gnupg
  setup_keys() {
    pacman-key --init && pacman-key --populate archlinuxarm &&
      gpg --homedir "$keys" --batch --check-trustdb
  }
  if ! setup_keys; then
    echo '@stage:Восстанавливаем базу доверия Arch Linux'
    gpgconf --homedir "$keys" --kill gpg-agent || true
    backup=$(mktemp -d /etc/pacman.d/backup.XXXXXXXX)
    if [ -d "$keys" ]; then mv "$keys" "$backup/gnupg"; fi
    install -d -m 700 "$keys"
    setup_keys || exit 1
  fi
  touch .keys
  exit 75
 fi
 echo '@stage:Обновляем базы пакетов'
 # Sync once. Resolve only runtime tools and their required dependencies.
 if ! pacman -Sy --needed --noconfirm archlinuxarm-keyring; then
  echo 'Не удалось обновить базы Arch. Проверь сеть и DNS. Подробности в журнале.'
  exit 1
 fi
 # Upgrade the owners of files split out into libgcc, libstdc++ and openssl-3
 # in the same transaction, so pacman can transfer ownership correctly.
 packages=(git python python-pip expat)
 for owner in gcc-libs openssl; do
  if pacman -Qq "$owner" >/dev/null 2>&1; then packages+=("$owner"); fi
 done
 cache=/var/cache/pacman/pkg
 plan=$(mktemp)
 pacman -Sp --needed --noconfirm --print-format '%f %s' "${packages[@]}" > "$plan"
 monitor() {
  local total=0 start=$SECONDS count=0 file size bytes elapsed left
  local pending="$plan.pending"
  : > "$pending"
  while read -r file size; do
   [[ $size =~ ^[0-9]+$ && ! -f "$cache/$file" ]] || continue
   printf "%s %s\n" "$file" "$size" >> "$pending"
   total=$((total+size))
  done < "$plan"
  (( total > 0 )) || return 0
  while true; do
   # pacman stages downloads in a temporary subdirectory before committing them.
   bytes=$(find "$cache" -maxdepth 2 -type f -printf '%f %s\n' 2>/dev/null |
    awk 'NR==FNR {limit[$1]=$2;next}
         {sub(/[.]part$/, "", $1); if ($1 in limit && $2>got[$1]) got[$1]=$2}
         END {for (k in got) s+=got[k]<limit[k]?got[k]:limit[k]; printf "%.0f",s}' "$pending" -)
   elapsed=$((SECONDS-start))
   if (( bytes>=total )); then echo '@stage:Проверяем пакеты Python и Git'; return 0; fi
   if (( bytes>0 && elapsed>1 )); then
    left=$(((total-bytes)*elapsed/bytes+1))
    echo "@progress:$((100*bytes/total)):Загрузка пакетов · осталось примерно $((left/60)) мин $((left%60)) с"
   fi
   sleep 3
  done
 }
 echo "@stage:Скачиваем пакеты Python и Git"
 monitor &
 watcher=$!
 rc=0
 pacman -Sw --needed --noconfirm "${packages[@]}" || rc=$?
 kill "$watcher" 2>/dev/null || true
 wait "$watcher" 2>/dev/null || true
 rm -f "$plan" "$plan.pending"
 [ "$rc" = 0 ] || exit "$rc"
 echo '@stage:Устанавливаем Python и Git'
 pacman -S --needed --noconfirm "${packages[@]}"
 exec 9>&-
 umask 077
 touch .prepared
 exit 76
fi
# Older prepared roots may still have the pre-split Python XML runtime.
if ! python -c 'import pyexpat' 2>/dev/null; then
 echo '@stage:Обновляем зависимости Python · expat'
 (umask 022; pacman -S --needed --noconfirm expat)
 python -c 'import pyexpat'
fi
bot=$1
branch=main
[ "$bot" != heroku ] || branch=master
home=/root/$bot
if [ ! -d "$home/.git" ]; then
 echo '@stage:Получаем список зависимостей'
 mkdir -p "/root/.deps-$bot"
 cd "/root/.deps-$bot"
 curl --fail --silent --show-error --location --retry 3 --connect-timeout 20 "https://raw.githubusercontent.com/$repo/$branch/requirements.txt" -o requirements.new
 test -s requirements.new
 if [ ! -f requirements.txt ] || ! python -c "import filecmp,sys;sys.exit(not filecmp.cmp('requirements.new','requirements.txt',shallow=False))"; then rm -f .venv/ready; fi
 mv requirements.new requirements.txt
else
 cd "$home"
fi
if [ ! -f .venv/ready ]; then
 echo '@stage:Устанавливаем зависимости'
 # A failed ensurepip can leave Python present but no pip or activation scripts.
 python -m venv --without-pip .venv
 .venv/bin/python -c 'import sys; assert sys.prefix != sys.base_prefix'
 if ! .venv/bin/python -m pip --version >/dev/null 2>&1; then
  echo '@stage:Настраиваем pip для зависимостей'
  python -m pip --python .venv/bin/python install --disable-pip-version-check --only-binary=:all: pip
  .venv/bin/python -m pip --version
  echo '@stage:Устанавливаем зависимости'
 fi
 # GCC locates cc1 and startup objects relative to its canonical executable.
 # PRoot moved the executable outside /usr/bin when emulating package hardlinks.
 for driver in gcc g++; do
  path=/usr/bin/$driver
  if [[ -L $path && -x $path && $(readlink "$path") == */host/links/.l2s.* ]]; then
   temp=$(mktemp /usr/bin/.eriska-driver.XXXXXXXX)
   install -m 755 "$path" "$temp"
   mv -Tf "$temp" "$path"
  fi
 done
 check_tool() {
  if [ "$1" = rust ]; then
   cargo --version && rustc --version
  else
   local testdir rc=0
   testdir=$(mktemp -d)
   printf 'int main(void){return 0;}\n' | gcc -x c - -o "$testdir/test" && "$testdir/test" || rc=$?
   rm -f "$testdir/test"
   rmdir "$testdir"
   return "$rc"
  fi
 }
 request_tool() {
  echo "@stage:Для сборки зависимости нужен $1"
  printf '%s\n' "$1" > /root/.build-tool
  exit 77
 }
 if pacman -Q gcc >/dev/null 2>&1 && ! check_tool gcc; then
  if command -v gcc >/dev/null; then
   gcc -print-search-dirs
   ls -l /usr/lib/gcc/*/*/cc1 /usr/bin/as /usr/bin/ld || true
   echo 'Не удалось собрать тестовую программу. См. журнал GCC.'
   exit 1
  fi
  request_tool gcc
 fi
 log=$(mktemp)
 .venv/bin/python -m pip install --disable-pip-version-check --prefer-binary -r requirements.txt 2>&1 | tee "$log"
 rc=${PIPESTATUS[0]}
 if ((rc != 0)); then
  tool=
  if grep -Eiq "(gcc|g[+][+]|cc).*(No such file|not found)|No such file or directory: .(gcc|cc|g[+][+]).|no acceptable C compiler" "$log"; then
   tool=gcc
  elif grep -Eiq "can.t find Rust compiler|cargo.*not (installed|found)|Rust compiler.*required" "$log"; then
   tool=rust
  fi
  tail -n 6 "$log"
  rm -f "$log"
  if [ -n "$tool" ] && ! check_tool "$tool"; then request_tool "$tool"; fi
  exit "$rc"
 fi
 rm -f "$log"
 .venv/bin/python -m pip check
 touch .venv/ready
fi
if [ ! -d "$home/.git" ]; then
 echo '@stage:Скачиваем юзербота'
 tmp=$(mktemp -d /root/clone.XXXXXXXX)
 git clone --single-branch --no-tags --progress --branch "$branch" "https://github.com/$repo.git" "$tmp/repo"
 python -c 'import filecmp,sys;sys.exit(not filecmp.cmp("requirements.txt",sys.argv[1],shallow=False))' "$tmp/repo/requirements.txt"  || { echo 'Зависимости изменились. Повтори установку.'; exit 1; }
 ln -s "$PWD/.venv" "$tmp/repo/.venv"
 if [ -e "$home" ]; then mv "$home" "$(mktemp -d /root/previous.XXXXXXXX)/$bot"; fi
 mv "$tmp/repo" "$home"
 rmdir "$tmp"
fi
cd "$home"
echo '@stage:Запускаем юзербота'
source .venv/bin/activate
echo '@bot'
# lafix loads sessions/ itself and opens the web wizard only if needed.
if [ "$1" = lafix ]; then
 exec python -u -m heroku --root --web-login
fi
exec python -u -m heroku --root --no-web

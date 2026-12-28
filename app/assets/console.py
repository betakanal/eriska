import base64
import fcntl
import os
import select
import struct

# Arch Linux aarch64: asm-generic/ioctls.h. Importing pty pulls in
# termios, which can require newer glibc symbols than the rootfs has.
TIOCSWINSZ = 0x5414

pid, master = os.forkpty()
if not pid:
    os.environ.update(TERM="xterm-256color", COLORTERM="truecolor", HISTFILE="/dev/null",
                      PS1=r"\[\e[38;5;147m\]\w\[\e[0m\] \[\e[38;5;121m\]❯\[\e[0m\] ")
    os.execv("/bin/bash", ["bash", "--norc", "--noprofile", "-i"])

def send(fd, data):
    while data:
        data = data[os.write(fd, data):]

pending = b""
try:
    while True:
        ready, _, _ = select.select([0, master], [], [])
        if master in ready:
            data = os.read(master, 16384)
            if not data:
                break
            send(1, data)
        if 0 in ready:
            chunk = os.read(0, 8192)
            if not chunk:
                break
            pending += chunk
            while b"\n" in pending:
                line, pending = pending.split(b"\n", 1)
                if line.startswith(b"R"):
                    cols, rows = map(int, line[1:].split())
                    fcntl.ioctl(master, TIOCSWINSZ, struct.pack("HHHH", rows, cols, 0, 0))
                elif line.startswith(b"D"):
                    send(master, base64.b64decode(line[1:]))
except OSError as error:
    if error.errno != 5:
        raise
finally:
    os.close(master)
